package com.empik.catalog.product.application;

import com.empik.catalog.product.domain.ProductFilter;
import com.empik.catalog.product.domain.ProductStatus;
import com.empik.catalog.shared.ApiException;
import java.util.UUID;

public final class ProductFilterFactory {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    private ProductFilterFactory() {}

    /** Filter for bulk id freeze (page/size unused by findIds). */
    public static ProductFilter matching(
            String q,
            UUID categoryId,
            ProductStatus status,
            UUID attrId,
            UUID dictValueId) {
        return normalize(q, categoryId, status, attrId, dictValueId, null, null, 0, DEFAULT_PAGE_SIZE);
    }

    public static ProductFilter normalize(
            String q,
            UUID categoryId,
            ProductStatus status,
            UUID attrId,
            UUID dictValueId,
            String sort,
            String order,
            Integer page,
            Integer size) {
        if ((attrId == null) != (dictValueId == null)) {
            throw ApiException.validation(
                    "attrId and dictValueId must both be set or both omitted",
                    "attrId",
                    "VALIDATION",
                    "attrId and dictValueId must both be set or both omitted");
        }
        boolean sortByName;
        if (sort == null || sort.isBlank() || sort.equals("updatedAt")) {
            sortByName = false;
        } else if (sort.equals("name")) {
            sortByName = true;
        } else {
            throw ApiException.validation("Invalid sort", "sort", "VALIDATION", "sort must be name or updatedAt");
        }
        boolean ascending;
        if (order == null || order.isBlank() || order.equalsIgnoreCase("desc")) {
            ascending = false;
        } else if (order.equalsIgnoreCase("asc")) {
            ascending = true;
        } else {
            throw ApiException.validation("Invalid order", "order", "VALIDATION", "order must be asc or desc");
        }
        String query = q == null || q.isBlank() ? null : q.trim();
        return new ProductFilter(
                query,
                categoryId,
                status,
                attrId,
                dictValueId,
                sortByName,
                ascending,
                Math.max(page == null ? 0 : page, 0),
                Math.min(Math.max(size == null ? DEFAULT_PAGE_SIZE : size, 1), MAX_PAGE_SIZE));
    }
}
