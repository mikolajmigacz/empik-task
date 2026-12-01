package com.empik.catalog.product.application;

import com.empik.catalog.category.application.CategoryService;
import com.empik.catalog.category.domain.AttributeDefinition;
import com.empik.catalog.category.domain.Category;
import com.empik.catalog.category.infrastructure.AttributeRepository;
import com.empik.catalog.category.infrastructure.CategoryRepository;
import com.empik.catalog.dictionary.domain.DictionaryValue;
import com.empik.catalog.dictionary.infrastructure.DictionaryRepository;
import com.empik.catalog.product.domain.Assignment;
import com.empik.catalog.product.domain.AttributeValue;
import com.empik.catalog.product.domain.AttributeValueValidator;
import com.empik.catalog.product.domain.CategoryAttributeRemapper;
import com.empik.catalog.product.domain.Completeness;
import com.empik.catalog.product.domain.EavRow;
import com.empik.catalog.product.domain.Product;
import com.empik.catalog.product.domain.ProductCommand;
import com.empik.catalog.product.domain.ProductStatus;
import com.empik.catalog.product.infrastructure.ProductAttributeRepository;
import com.empik.catalog.product.infrastructure.ProductRepository;
import com.empik.catalog.shared.ApiException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository products;
    private final ProductAttributeRepository attributeValues;
    private final CategoryRepository categories;
    private final AttributeRepository attributes;
    private final DictionaryRepository dictionaries;
    private final CategoryService categoryService;
    private final Completeness completeness;
    private final CategoryAttributeRemapper remapper;
    private final ProductQueryService queries;

    public ProductService(
            ProductRepository products,
            ProductAttributeRepository attributeValues,
            CategoryRepository categories,
            AttributeRepository attributes,
            DictionaryRepository dictionaries,
            CategoryService categoryService,
            Completeness completeness,
            CategoryAttributeRemapper remapper,
            ProductQueryService queries) {
        this.products = products;
        this.attributeValues = attributeValues;
        this.categories = categories;
        this.attributes = attributes;
        this.dictionaries = dictionaries;
        this.categoryService = categoryService;
        this.completeness = completeness;
        this.remapper = remapper;
        this.queries = queries;
    }

    public Product get(UUID id) {
        return queries.get(id);
    }

    @Transactional
    public Product create(ProductCommand command) {
        return apply(UUID.randomUUID(), null, command, command.attributes());
    }

    @Transactional
    public Product update(UUID productId, ProductCommand command) {
        Product existing = queries.get(productId);
        if (command.expectedVersion() == null) {
            throw ApiException.required("version");
        }
        List<Assignment> assignments = command.attributes();
        if (!command.categoryId().equals(existing.categoryId())) {
            assignments = remapper.remap(
                    assignments,
                    categoryService.effectiveAttributes(existing.categoryId()),
                    categoryService.effectiveAttributes(command.categoryId()),
                    id -> attributes.findById(id).orElse(null));
        }
        return apply(productId, existing, command, assignments);
    }

    @Transactional
    public Product setAttributeValue(UUID productId, UUID attributeDefinitionId, List<AttributeValue> values) {
        Product existing = queries.get(productId);
        Category category = categories.findById(existing.categoryId())
                .orElseThrow(() -> ApiException.notFound("Category not found: " + existing.categoryId()));
        List<AttributeDefinition> effective = categoryService.effectiveAttributes(existing.categoryId());
        AttributeDefinition def = effective.stream()
                .filter(d -> d.id().equals(attributeDefinitionId))
                .findFirst()
                .orElseThrow(() -> ApiException.attributeNotInCategory(attributeDefinitionId));
        validateValues(def, values);

        attributeValues.deleteRows(productId, attributeDefinitionId);
        attributeValues.insertRows(toRows(productId, List.of(new Assignment(attributeDefinitionId, values))));

        Map<UUID, List<AttributeValue>> all = attributeValues.findRows(productId).stream()
                .collect(Collectors.groupingBy(
                        EavRow::attributeDefinitionId,
                        Collectors.mapping(EavRow::toValue, Collectors.toList())));
        Completeness.Result result = completeness.evaluate(effective, all, dictionaryMembership(all));
        if (existing.status() == ProductStatus.ACTIVE) {
            completeness.assertCanBeActive(result);
        }

        Product updated = new Product(
                existing.id(),
                existing.ean(),
                existing.name(),
                existing.categoryId(),
                existing.status(),
                Instant.now(),
                existing.version() + 1,
                category.pathLabel(),
                result.filled(),
                result.total());
        casUpdate(updated, existing.version());
        return updated;
    }

    private Product apply(UUID productId, Product existing, ProductCommand cmd, List<Assignment> assignments) {
        Category category = categories.findById(cmd.categoryId())
                .orElseThrow(() -> ApiException.notFound("Category not found: " + cmd.categoryId()));
        List<AttributeDefinition> effective = categoryService.effectiveAttributes(cmd.categoryId());
        Map<UUID, AttributeDefinition> effectiveById =
                effective.stream().collect(Collectors.toMap(AttributeDefinition::id, Function.identity()));

        Map<UUID, List<AttributeValue>> valuesByDef = new HashMap<>();
        for (Assignment a : assignments) {
            AttributeDefinition def = effectiveById.get(a.attributeDefinitionId());
            if (def == null) {
                throw ApiException.attributeNotInCategory(a.attributeDefinitionId());
            }
            validateValues(def, a.values());
            valuesByDef.put(a.attributeDefinitionId(), a.values());
        }

        if (products.eanTaken(cmd.ean(), existing == null ? null : existing.id())) {
            throw ApiException.conflict("EAN already exists: " + cmd.ean());
        }

        Completeness.Result result = completeness.evaluate(effective, valuesByDef, dictionaryMembership(valuesByDef));
        if (cmd.status() == ProductStatus.ACTIVE) {
            completeness.assertCanBeActive(result);
        }

        Product product = new Product(
                productId,
                cmd.ean(),
                cmd.name(),
                cmd.categoryId(),
                cmd.status(),
                Instant.now(),
                existing == null ? 0 : existing.version() + 1,
                category.pathLabel(),
                result.filled(),
                result.total());
        try {
            if (existing == null) {
                products.insert(product);
            } else {
                casUpdate(product, cmd.expectedVersion());
            }
        } catch (DuplicateKeyException e) {
            throw ApiException.conflict("EAN already exists: " + cmd.ean());
        }

        attributeValues.deleteRows(productId);
        attributeValues.insertRows(toRows(productId, assignments));
        return product;
    }

    private void casUpdate(Product product, int expectedVersion) {
        if (products.update(product, expectedVersion) == 0) {
            throw ApiException.optimisticLock(product.id());
        }
    }

    private void validateValues(AttributeDefinition def, List<AttributeValue> values) {
        List<UUID> ids = values.stream()
                .filter(AttributeValue.Dictionary.class::isInstance)
                .map(v -> ((AttributeValue.Dictionary) v).dictionaryValueId())
                .toList();
        Map<UUID, DictionaryValue> dictById = dictionaries.findValuesByIds(ids).stream()
                .collect(Collectors.toMap(DictionaryValue::id, Function.identity()));
        AttributeValueValidator.validate(def, values, dictById);
    }

    private Map<UUID, UUID> dictionaryMembership(Map<UUID, List<AttributeValue>> valuesByDef) {
        List<UUID> ids = valuesByDef.values().stream()
                .flatMap(List::stream)
                .filter(AttributeValue.Dictionary.class::isInstance)
                .map(v -> ((AttributeValue.Dictionary) v).dictionaryValueId())
                .distinct()
                .toList();
        return dictionaries.findValuesByIds(ids).stream()
                .collect(Collectors.toMap(DictionaryValue::id, DictionaryValue::dictionaryId));
    }

    private static List<EavRow> toRows(UUID productId, List<Assignment> assignments) {
        List<EavRow> rows = new ArrayList<>();
        for (Assignment a : assignments) {
            for (AttributeValue v : a.values()) {
                rows.add(EavRow.of(productId, a.attributeDefinitionId(), v));
            }
        }
        return rows;
    }
}
