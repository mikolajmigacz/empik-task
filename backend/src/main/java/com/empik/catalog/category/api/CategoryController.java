package com.empik.catalog.category.api;

import com.empik.catalog.category.application.CategoryService;
import com.empik.catalog.category.domain.AttributeDefinition;
import com.empik.catalog.category.domain.CategoryNode;

import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categories;

    public CategoryController(CategoryService categories) {
        this.categories = categories;
    }

    @GetMapping("/tree")
    public List<CategoryNode> tree() {
        return categories.tree();
    }

    @GetMapping("/{id}/effective-attributes")
    public List<AttributeDefinition> effectiveAttributes(@PathVariable UUID id) {
        return categories.effectiveAttributes(id);
    }
}
