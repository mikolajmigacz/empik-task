package com.empik.catalog.shared;

import com.empik.catalog.product.api.dto.ProductResponse;
import com.empik.catalog.product.application.ProductQueryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    private final ProductQueryService products;

    public ApiExceptionHandler(ProductQueryService products) {
        this.products = products;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> handle(ApiException ex) {
        // OPTIMISTIC_LOCK carries the winning state so the client can reconcile.
        ProductResponse current = ex.productId() == null
                ? null
                : products.findDetail(ex.productId()).map(ProductResponse::from).orElse(null);
        return ResponseEntity.status(ex.status())
                .body(new ApiError(ex.type(), ex.code(), ex.getMessage(), ex.fields(), current));
    }
}
