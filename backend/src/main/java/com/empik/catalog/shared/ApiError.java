package com.empik.catalog.shared;

import com.empik.catalog.product.api.dto.ProductResponse;
import java.util.List;

public record ApiError(
        String type, String code, String message, List<ApiException.FieldError> fields, ProductResponse current) {
}
