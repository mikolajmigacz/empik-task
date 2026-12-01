package com.empik.catalog.category.domain;

import java.util.List;
import java.util.UUID;

public record CategoryNode(
        UUID id, UUID parentId, String name, String path, String pathLabel, List<CategoryNode> children) {
}
