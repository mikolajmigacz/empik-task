package com.empik.catalog.product.application;

import com.empik.catalog.category.domain.AttributeDefinition;
import com.empik.catalog.category.domain.Category;
import com.empik.catalog.category.infrastructure.AttributeRepository;
import com.empik.catalog.category.infrastructure.CategoryRepository;
import com.empik.catalog.dictionary.domain.DictionaryValue;
import com.empik.catalog.dictionary.infrastructure.DictionaryRepository;
import com.empik.catalog.product.domain.EavRow;
import com.empik.catalog.product.domain.Product;
import com.empik.catalog.product.domain.ProductDetail;
import com.empik.catalog.product.domain.ProductFilter;
import com.empik.catalog.product.infrastructure.ProductAttributeRepository;
import com.empik.catalog.product.infrastructure.ProductRepository;
import com.empik.catalog.shared.ApiException;
import com.empik.catalog.shared.Page;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class ProductQueryService {

    private final ProductRepository products;
    private final ProductAttributeRepository attributes;
    private final CategoryRepository categories;
    private final AttributeRepository attributeDefs;
    private final DictionaryRepository dictionaries;

    public ProductQueryService(
            ProductRepository products,
            ProductAttributeRepository attributes,
            CategoryRepository categories,
            AttributeRepository attributeDefs,
            DictionaryRepository dictionaries) {
        this.products = products;
        this.attributes = attributes;
        this.categories = categories;
        this.attributeDefs = attributeDefs;
        this.dictionaries = dictionaries;
    }

    public Product get(UUID id) {
        return products.findById(id).orElseThrow(() -> ApiException.notFound("Product not found: " + id));
    }

    public Optional<ProductDetail> findDetail(UUID id) {
        return products.findById(id).map(this::detail);
    }

    public ProductDetail detail(Product product) {
        List<EavRow> rows = attributes.findRows(product.id());
        List<UUID> defIds = rows.stream().map(EavRow::attributeDefinitionId).distinct().toList();
        Map<UUID, String> codes = attributeDefs.findByIds(defIds).stream()
                .collect(Collectors.toMap(AttributeDefinition::id, AttributeDefinition::code));
        List<UUID> dictValueIds =
                rows.stream().map(EavRow::dictionaryValueId).filter(v -> v != null).distinct().toList();
        Map<UUID, String> labels = dictionaries.findValuesByIds(dictValueIds).stream()
                .collect(Collectors.toMap(DictionaryValue::id, DictionaryValue::value));
        return new ProductDetail(product, rows, codes, labels);
    }

    public Page<Product> list(ProductFilter filter) {
        Optional<String> prefix = pathPrefix(filter);
        if (filter.categoryId() != null && prefix.isEmpty()) {
            return new Page<>(List.of(), filter.page(), filter.size(), 0);
        }
        String path = prefix.orElse(null);
        return new Page<>(products.search(filter, path), filter.page(), filter.size(), products.count(filter, path));
    }

    /** All product ids matching the filter (no paging) — used to freeze bulk membership. */
    public List<UUID> findIds(ProductFilter filter) {
        Optional<String> prefix = pathPrefix(filter);
        if (filter.categoryId() != null && prefix.isEmpty()) {
            return List.of();
        }
        return products.findIds(filter, prefix.orElse(null));
    }

    private Optional<String> pathPrefix(ProductFilter filter) {
        if (filter.categoryId() == null) {
            return Optional.empty();
        }
        return categories.findById(filter.categoryId()).map(Category::path);
    }
}
