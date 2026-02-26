package com.example.productmgmt.controller;

import com.example.productmgmt.dto.ApiResponse;
import com.example.productmgmt.dto.ProductDTO;
import com.example.productmgmt.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * ProductController — REST API Controller
 *
 * This class is the entry point for all HTTP requests related to products.
 * It maps HTTP requests to service method calls and returns structured responses.
 *
 * @RestController is a composed annotation combining:
 *   @Controller  — Marks this as a Spring MVC controller (component-scanned).
 *   @ResponseBody — Automatically serializes return values to JSON via Jackson.
 *   Without @ResponseBody, return values would be interpreted as view names.
 *
 * @RequestMapping("/api/v1/products") — Base URL prefix for all methods.
 *   URI versioning (/v1/) is a common API versioning strategy.
 *   All @GetMapping, @PostMapping, etc. paths are relative to this base.
 *
 * @RequiredArgsConstructor — Constructor injection for ProductService.
 *   Preferred over @Autowired field injection because:
 *     - Injected field is final (immutable after construction).
 *     - Easier to test: just call new ProductController(mockService).
 *     - Clearly shows required dependencies.
 *
 * @Validated — Enables constraint validation on method parameters (@PathVariable,
 *   @RequestParam). Works with @Positive, @NotBlank on individual params.
 *   Note: @Valid on @RequestBody (method parameter) doesn't require @Validated on class.
 *
 * @Tag — Springdoc annotation that groups all methods under "Products" in Swagger UI.
 *
 * @Slf4j — Lombok Logger.
 *
 * Controller responsibilities (ONLY):
 *   1. Accept and validate HTTP requests.
 *   2. Delegate to the service layer.
 *   3. Return appropriate HTTP status codes and response bodies.
 * Business logic belongs in the service layer, not here.
 */
@RestController
@RequestMapping("/api/v1/products")
@Validated
@Tag(name = "Products", description = "REST API for Product CRUD operations")
public class ProductController {

    private static final Logger log = LoggerFactory.getLogger(ProductController.class);

    private final ProductService productService;

    /** Constructor injection — Spring auto-wires the single constructor. */
    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // ================================================================
    // CREATE
    // ================================================================

    /**
     * POST /api/v1/products — Create a new product.
     *
     * @PostMapping — handles HTTP POST requests. POST is used for resource creation
     *   (not idempotent: sending the same request twice creates two resources).
     *
     * @RequestBody — Deserializes the HTTP request body (JSON) into a ProductDTO.
     *   Jackson (auto-configured by Spring Boot) handles the JSON-to-Java conversion.
     *
     * @Valid — Triggers Bean Validation on the ProductDTO object BEFORE the method
     *   runs. Validation errors throw MethodArgumentNotValidException, which is
     *   handled by GlobalExceptionHandler to return a structured 400 response.
     *
     * ResponseEntity<ApiResponse<ProductDTO>>:
     *   - ResponseEntity allows full control over HTTP status code, headers, and body.
     *   - ApiResponse<ProductDTO> wraps the product in our standard envelope.
     *   - HTTP 201 Created is the correct status for successful resource creation.
     *     Use ResponseEntity.status(HttpStatus.CREATED) to set this.
     *
     * @Operation — Springdoc annotation describing this endpoint in Swagger UI.
     *
     * @param productDTO the product to create (validated before reaching this method)
     * @return 201 Created with the created product in the response body
     */
    @PostMapping
    @Operation(
        summary = "Create a new product",
        description = "Creates a new product with the provided details. Product name must be unique."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Product created successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or duplicate name"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<ApiResponse<ProductDTO>> createProduct(
            @Valid @RequestBody ProductDTO productDTO) {

        log.info("REST POST /api/v1/products — creating product: {}", productDTO.getName());
        ProductDTO created = productService.createProduct(productDTO);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Product created successfully", created));
    }

    // ================================================================
    // READ — All Products
    // ================================================================

    /**
     * GET /api/v1/products — Retrieve all active products.
     *
     * @GetMapping — handles HTTP GET requests. GET is safe and idempotent.
     *
     * ResponseEntity.ok() is a shortcut for ResponseEntity.status(200).
     * HTTP 200 OK is appropriate for successful GET responses returning data.
     *
     * The List<ProductDTO> returned by the service is wrapped in ApiResponse
     * before serialization, ensuring consistent response structure.
     *
     * @return 200 OK with list of all active products
     */
    @GetMapping
    @Operation(
        summary = "Get all products",
        description = "Retrieves all active products. Results may be cached for performance."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Products retrieved successfully")
    public ResponseEntity<ApiResponse<List<ProductDTO>>> getAllProducts() {
        log.info("REST GET /api/v1/products — fetching all products");
        List<ProductDTO> products = productService.getAllProducts();
        return ResponseEntity.ok(
                ApiResponse.success("Products retrieved successfully", products));
    }

    // ================================================================
    // READ — Single Product by ID
    // ================================================================

    /**
     * GET /api/v1/products/{id} — Retrieve a product by ID.
     *
     * @GetMapping("/{id}") — The {id} is a URI template variable (path variable).
     *
     * @PathVariable — Binds the {id} segment from the URI to the 'id' parameter.
     *   Example: GET /api/v1/products/42 → id = 42L
     *
     * @Positive — Bean Validation constraint on the path variable (works because
     *   @Validated is on the class). Rejects non-positive IDs before hitting the service.
     *
     * The service throws ProductNotFoundException for missing IDs,
     * which the GlobalExceptionHandler converts to HTTP 404.
     *
     * @param id the product's primary key (must be positive)
     * @return 200 OK with the product, or 404 if not found
     */
    @GetMapping("/{id}")
    @Operation(
        summary = "Get product by ID",
        description = "Retrieves a single product by its unique identifier."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Product found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Product not found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid ID format")
    })
    public ResponseEntity<ApiResponse<ProductDTO>> getProductById(
            @Parameter(description = "Product ID", example = "1")
            @PathVariable @Positive(message = "Product ID must be a positive number") Long id) {

        log.info("REST GET /api/v1/products/{} — fetching product", id);
        ProductDTO product = productService.getProductById(id);
        return ResponseEntity.ok(ApiResponse.success("Product retrieved successfully", product));
    }

    // ================================================================
    // UPDATE
    // ================================================================

    /**
     * PUT /api/v1/products/{id} — Update an existing product.
     *
     * @PutMapping("/{id}") — PUT is used for full resource replacement (idempotent).
     *   Sending the same PUT request multiple times produces the same result.
     *   Contrast with PATCH, which applies partial updates.
     *
     * We use PUT here with full object replacement semantics — all fields in the DTO
     * overwrite the existing values. For partial updates, @PatchMapping would be used.
     *
     * Both @PathVariable (from URI) and @RequestBody (from request body) are used together.
     * The ID in the URI is the canonical identifier; the ID in the body (if any) is ignored.
     *
     * @param id         the product to update
     * @param productDTO the new product data
     * @return 200 OK with the updated product
     */
    @PutMapping("/{id}")
    @Operation(
        summary = "Update a product",
        description = "Fully updates an existing product. All fields are replaced with provided values."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Product updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Product not found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed")
    })
    public ResponseEntity<ApiResponse<ProductDTO>> updateProduct(
            @Parameter(description = "Product ID to update", example = "1")
            @PathVariable @Positive Long id,
            @Valid @RequestBody ProductDTO productDTO) {

        log.info("REST PUT /api/v1/products/{} — updating product", id);
        ProductDTO updated = productService.updateProduct(id, productDTO);
        return ResponseEntity.ok(ApiResponse.success("Product updated successfully", updated));
    }

    // ================================================================
    // DELETE
    // ================================================================

    /**
     * DELETE /api/v1/products/{id} — Delete a product.
     *
     * @DeleteMapping("/{id}") — DELETE is idempotent: deleting a resource that
     *   doesn't exist should not differ in outcome from deleting one that does
     *   (though we return 404 on first attempt for better client UX).
     *
     * HTTP 204 No Content — the standard response for successful deletion.
     *   The response has no body (the resource no longer exists).
     *   ApiResponse<Void> is used in the type signature; the body is the ApiResponse message.
     *   We return 200 here with a confirmation message for better UX.
     *
     * @param id the product to delete
     * @return 200 OK with deletion confirmation message
     */
    @DeleteMapping("/{id}")
    @Operation(
        summary = "Delete a product",
        description = "Permanently deletes a product by ID. This operation cannot be undone."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Product deleted successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Product not found")
    })
    public ResponseEntity<ApiResponse<Void>> deleteProduct(
            @Parameter(description = "Product ID to delete", example = "1")
            @PathVariable @Positive Long id) {

        log.info("REST DELETE /api/v1/products/{} — deleting product", id);
        productService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.success("Product deleted successfully"));
    }

    // ================================================================
    // SEARCH
    // ================================================================

    /**
     * GET /api/v1/products/search?name=laptop — Search products by name.
     *
     * @GetMapping("/search") — Adds /search path under the base /api/v1/products.
     *   Full URL: GET /api/v1/products/search?name=laptop
     *
     * @RequestParam — Binds HTTP query parameters to method parameters.
     *   required=true (default): the 'name' parameter must be present.
     *   defaultValue="": if name is absent, use empty string (returns all).
     *
     * Using query parameters for search (not path variables) follows REST conventions:
     *   Path variables → identify a specific resource: /products/42
     *   Query parameters → filter/search a collection:  /products/search?name=laptop
     *
     * @param name the search term (partial match, case-insensitive)
     * @return 200 OK with list of matching products
     */
    @GetMapping("/search")
    @Operation(
        summary = "Search products by name",
        description = "Performs a case-insensitive partial name search across all products."
    )
    public ResponseEntity<ApiResponse<List<ProductDTO>>> searchProducts(
            @Parameter(description = "Search term (partial name match)", example = "laptop")
            @RequestParam(required = false, defaultValue = "") String name) {

        log.info("REST GET /api/v1/products/search?name={}", name);
        List<ProductDTO> results = productService.searchProductsByName(name);
        return ResponseEntity.ok(
                ApiResponse.success("Search completed. Found " + results.size() + " product(s).", results));
    }

    /**
     * GET /api/v1/products/price-range?min=100&max=500 — Filter by price range.
     *
     * @RequestParam with defaultValue — provides fallback values if parameters are omitted.
     *   Clients can call /products/price-range without parameters to get all products
     *   within a very wide default range.
     *
     * @param min minimum price (inclusive)
     * @param max maximum price (inclusive)
     * @return 200 OK with products in the price range, ordered by price ascending
     */
    @GetMapping("/price-range")
    @Operation(
        summary = "Filter products by price range",
        description = "Returns products whose price falls within the specified range (inclusive), sorted by price."
    )
    public ResponseEntity<ApiResponse<List<ProductDTO>>> getProductsByPriceRange(
            @Parameter(description = "Minimum price", example = "100.0")
            @RequestParam(defaultValue = "0") Double min,
            @Parameter(description = "Maximum price", example = "1000.0")
            @RequestParam(defaultValue = "999999") Double max) {

        log.info("REST GET /api/v1/products/price-range?min={}&max={}", min, max);
        List<ProductDTO> results = productService.getProductsByPriceRange(min, max);
        return ResponseEntity.ok(
                ApiResponse.success("Found " + results.size() + " product(s) in price range.", results));
    }
}
