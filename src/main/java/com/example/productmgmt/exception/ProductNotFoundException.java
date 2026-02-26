package com.example.productmgmt.exception;

/**
 * ProductNotFoundException — Custom Business Exception
 *
 * This is a domain-specific exception that signals a product lookup failure.
 * It extends RuntimeException (an unchecked exception), which means:
 *   - Callers are NOT forced to declare or catch it (unlike checked exceptions).
 *   - It participates in Spring's transaction rollback mechanism by default
 *     (Spring rolls back on RuntimeException and Error by default).
 *   - It propagates up the call stack until caught by the GlobalExceptionHandler.
 *
 * Design principle: Use specific, named exceptions rather than generic ones
 * (e.g., RuntimeException("not found")) so that:
 *   1. Exception handlers can distinguish and respond differently per type.
 *   2. Stack traces are more meaningful and self-documenting.
 *   3. @ExceptionHandler(ProductNotFoundException.class) maps it to HTTP 404.
 */
public class ProductNotFoundException extends RuntimeException {

    /**
     * serialVersionUID is required for Serializable classes (RuntimeException is Serializable).
     * Using a fixed value ensures deserialization compatibility across versions.
     */
    private static final long serialVersionUID = 1L;

    /**
     * Constructor for ID-based lookup failures.
     * Generates a descriptive message like: "Product not found with id: 42"
     *
     * @param id the product ID that was not found in the database
     */
    public ProductNotFoundException(Long id) {
        super("Product not found with id: " + id);
    }

    /**
     * Constructor for name-based lookup failures.
     * Generates a descriptive message like: "Product not found with name: 'Laptop'"
     *
     * @param name the product name that was not found in the database
     */
    public ProductNotFoundException(String name) {
        super("Product not found with name: '" + name + "'");
    }

    /**
     * Constructor for custom error messages.
     * Allows callers to provide any descriptive message.
     *
     * @param field   the field/attribute that failed lookup (e.g., "id", "name")
     * @param value   the value that was searched (displayed in the message)
     */
    public ProductNotFoundException(String field, Object value) {
        super("Product not found with " + field + ": " + value);
    }
}
