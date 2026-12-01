package com.empik.catalog.category.domain;

import java.util.UUID;

public record Category(UUID id, UUID parentId, String name, String path, String pathLabel) {
}
