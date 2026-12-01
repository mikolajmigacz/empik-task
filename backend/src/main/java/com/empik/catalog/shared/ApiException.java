package com.empik.catalog.shared;

import com.empik.catalog.product.domain.Product;

import java.util.List;
import java.util.UUID;

public class ApiException extends RuntimeException {

    public record FieldError(String name, String code, String message) {
    }

    private final String code;
    private final int status;
    private final List<FieldError> fields;
    private final UUID productId;

    private ApiException(String code, String message, int status, List<FieldError> fields, UUID productId) {
        super(message);
        this.code = code;
        this.status = status;
        this.fields = fields;
        this.productId = productId;
    }

    public String code() {
        return code;
    }

    public int status() {
        return status;
    }

    public List<FieldError> fields() {
        return fields;
    }

    /** Set only for OPTIMISTIC_LOCK: the product whose current state is returned to the client. */
    public UUID productId() {
        return productId;
    }

    public String type() {
        return "https://catalog.local/problems/" + code.toLowerCase();
    }

    public static ApiException notFound(String message) {
        return new ApiException("NOT_FOUND", message, 404, List.of(), null);
    }

    public static ApiException conflict(String message) {
        return new ApiException("CODE_CONFLICT", message, 409, List.of(), null);
    }

    public static ApiException validation(String message, String field, String fieldCode, String fieldMessage) {
        return new ApiException("VALIDATION", message, 400, List.of(new FieldError(field, fieldCode, fieldMessage)), null);
    }

    public static ApiException required(String field) {
        return validation(field + " is required", field, "REQUIRED", field + " is required");
    }

    public static ApiException activeIncomplete(List<String> missingCodes) {
        return new ApiException(
                "ACTIVE_INCOMPLETE",
                "Product cannot be ACTIVE: missing required attributes",
                422,
                missingCodes.stream()
                        .map(c -> new FieldError(c, "REQUIRED", "Required attribute missing or empty"))
                        .toList(),
                null);
    }

    public static ApiException attributeNotInCategory(UUID attributeDefinitionId) {
        return new ApiException(
                "ATTRIBUTE_NOT_IN_CATEGORY",
                "Attribute definition not in category effective set: " + attributeDefinitionId,
                422,
                List.of(),
                null);
    }

    public static ApiException optimisticLock(UUID productId) {
        return new ApiException(
                "OPTIMISTIC_LOCK", "Product was modified by another request", 409, List.of(), productId);
    }

    public static ApiException bulkAttrTypeUnsupported(UUID attributeDefinitionId) {
        return new ApiException(
                "BULK_ATTR_TYPE_UNSUPPORTED",
                "Bulk supports DICTIONARY attributes only: " + attributeDefinitionId,
                400,
                List.of(),
                null);
    }
}
