package com.empik.catalog.category.application;

import com.empik.catalog.category.domain.AttributeDefinition;
import com.empik.catalog.category.domain.Category;
import com.empik.catalog.category.domain.CategoryNode;
import com.empik.catalog.category.infrastructure.AttributeRepository;
import com.empik.catalog.category.infrastructure.CategoryRepository;

import com.empik.catalog.shared.ApiException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class CategoryService {

    private final CategoryRepository categories;
    private final AttributeRepository attributes;

    public CategoryService(CategoryRepository categories, AttributeRepository attributes) {
        this.categories = categories;
        this.attributes = attributes;
    }

    public List<CategoryNode> tree() {
        Map<UUID, List<Category>> byParent = new java.util.HashMap<>();
        List<Category> roots = new ArrayList<>();
        for (Category c : categories.findAll()) {
            if (c.parentId() == null) {
                roots.add(c);
            } else {
                byParent.computeIfAbsent(c.parentId(), k -> new ArrayList<>()).add(c);
            }
        }
        return buildNodes(roots, byParent);
    }

    private static List<CategoryNode> buildNodes(List<Category> level, Map<UUID, List<Category>> byParent) {
        return level.stream()
                .sorted(Comparator.comparing(Category::path))
                .map(c -> new CategoryNode(
                        c.id(),
                        c.parentId(),
                        c.name(),
                        c.path(),
                        c.pathLabel(),
                        buildNodes(byParent.getOrDefault(c.id(), List.of()), byParent)))
                .toList();
    }

    public List<AttributeDefinition> effectiveAttributes(UUID categoryId) {
        List<Category> chain = categories.findChainFromRoot(categoryId);
        if (chain.isEmpty()) {
            throw ApiException.notFound("Category not found: " + categoryId);
        }
        Map<UUID, Integer> depthByCategory = new java.util.HashMap<>();
        for (int i = 0; i < chain.size(); i++) {
            depthByCategory.put(chain.get(i).id(), i);
        }
        List<AttributeDefinition> defs = attributes.findByOwnerCategoryIds(depthByCategory.keySet());

        Set<String> seen = new HashSet<>();
        for (AttributeDefinition d : defs) {
            if (!seen.add(d.code())) {
                throw new IllegalStateException("Duplicate attribute code in ancestry: " + d.code());
            }
        }
        return defs.stream()
                .sorted(Comparator.<AttributeDefinition>comparingInt(d -> depthByCategory.get(d.ownerCategoryId()))
                        .thenComparing(AttributeDefinition::code))
                .collect(Collectors.toList());
    }
}
