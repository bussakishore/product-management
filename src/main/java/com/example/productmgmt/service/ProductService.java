package com.example.productmgmt.service;

import com.example.productmgmt.dto.ProductDTO;

import java.util.List;

/**
 * ProductService — Service Layer Interface
 *
 * Defining the service as an interface (rather than a concrete class) follows
 * several important design principles:
 *
 * 1. Program to an Interface (SOLID — Dependency Inversion Principle):
 *    The controller depends on ProductService (abstraction), not ProductServiceImpl
 *    (concrete). This decouples layers.
 *
 * 2. Easy Mocking in Tests:
 *    Mockito can mock interfaces trivially. @MockBean ProductService in tests
 *    doesn't require loading the real implementation.
 *
 * 3. Swappability:
 *    Multiple implementations can exist (e.g., ProductServiceImpl for production,
 *    MockProductService for demos). Spring selects via @Primary or @Qualifier.
 *
 * 4. Spring AOP Proxy Compatibility:
 *    Spring's JDK dynamic proxy (default for interface-backed beans) works seamlessly
 *    with @Transactional, @Cacheable, and @Aspect interceptors.
 *
 * All method signatures use DTOs (not entities) — the service layer is the boundary
 * between the web layer (DTOs) and the persistence layer (entities).
 */
public interface ProductService {

    /**
     * Creates a new product from the provided DTO.
     * Validates for duplicate names before persisting.
     *
     * @param productDTO the product data to create (name, description, price are required)
     * @return the created product as a DTO with server-generated id and timestamps
     * @throws IllegalArgumentException if a product with the same name already exists
     */
    ProductDTO createProduct(ProductDTO productDTO);

    /**
     * Retrieves all active products from the database.
     * Results may be cached; see ProductServiceImpl for caching strategy.
     *
     * @return list of all active products as DTOs; empty list if none exist
     */
    List<ProductDTO> getAllProducts();

    /**
     * Retrieves a single product by its unique ID.
     * Cached individually per product ID.
     *
     * @param id the product's primary key
     * @return the product DTO if found
     * @throws com.example.productmgmt.exception.ProductNotFoundException if not found
     */
    ProductDTO getProductById(Long id);

    /**
     * Updates an existing product's fields.
     * Only the fields present in the DTO are updated; ID cannot be changed.
     *
     * @param id         the product's primary key to update
     * @param productDTO the new values to apply
     * @return the updated product as a DTO
     * @throws com.example.productmgmt.exception.ProductNotFoundException if product not found
     */
    ProductDTO updateProduct(Long id, ProductDTO productDTO);

    /**
     * Permanently deletes a product from the database.
     * This is a hard delete — use updateProduct with active=false for soft delete.
     *
     * @param id the product's primary key to delete
     * @throws com.example.productmgmt.exception.ProductNotFoundException if product not found
     */
    void deleteProduct(Long id);

    /**
     * Searches for products by partial name match (case-insensitive).
     *
     * @param name the search term (partial name is accepted)
     * @return list of matching products as DTOs; empty list if no matches
     */
    List<ProductDTO> searchProductsByName(String name);

    /**
     * Retrieves all products within a given price range (inclusive bounds).
     *
     * @param minPrice minimum price bound
     * @param maxPrice maximum price bound
     * @return list of products in the range, ordered by price ascending
     */
    List<ProductDTO> getProductsByPriceRange(Double minPrice, Double maxPrice);
}
