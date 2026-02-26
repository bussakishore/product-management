package com.example.productmgmt.service.impl;

import com.example.productmgmt.annotation.LogExecutionTime;
import com.example.productmgmt.dto.ProductDTO;
import com.example.productmgmt.entity.Product;
import com.example.productmgmt.exception.ProductNotFoundException;
import com.example.productmgmt.repository.ProductRepository;
import com.example.productmgmt.service.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * ProductServiceImpl — Business Logic Implementation
 *
 * @Service     : Registers this as a Spring service-layer bean.
 * @Transactional (class-level): All public methods run inside a transaction by default.
 *   Individual methods can override with their own @Transactional attributes.
 *
 * Constructor injection is used for ProductRepository:
 *   - The single-constructor rule: Spring auto-wires when there is exactly one constructor.
 *   - Immutable dependency (final field).
 *   - No @Autowired annotation required (Spring 4.3+).
 *
 * Caching strategy:
 *   "products" cache — stores the full product list; evicted on any write.
 *   "product" cache  — stores individual products keyed by ID.
 */
@Service
@Transactional
public class ProductServiceImpl implements ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductServiceImpl.class);

    private final ProductRepository productRepository;

    /** Constructor injection — Spring automatically uses this single constructor. */
    public ProductServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Creates a new product.
     *
     * @LogExecutionTime — triggers AOP @Around advice to measure and log execution time.
     * @CacheEvict(allEntries=true) — invalidates the full "products" list cache so the
     *   next getAllProducts() fetches fresh data including the newly created product.
     *
     * Business rule: product names must be unique. Checked before saving to provide
     * a clear error message instead of letting a DB constraint violation bubble up.
     */
    @Override
    @LogExecutionTime
    @CacheEvict(value = "products", allEntries = true)
    public ProductDTO createProduct(ProductDTO productDTO) {
        log.info("Creating product with name: {}", productDTO.getName());

        if (productRepository.findByName(productDTO.getName()).isPresent()) {
            throw new IllegalArgumentException(
                    "A product with name '" + productDTO.getName() + "' already exists.");
        }

        Product product = mapToEntity(productDTO);
        Product saved = productRepository.save(product);
        log.info("Product created with id: {}", saved.getId());
        return mapToDTO(saved);
    }

    /**
     * Retrieves all active products.
     *
     * @Transactional(readOnly=true) — Hibernate skips dirty-checking at flush time,
     *   improving performance for read-only queries.
     * @Cacheable("products") — on cache hit, returns stored result immediately without
     *   executing the method body. On cache miss, executes and stores the result.
     * Isolation.READ_COMMITTED — only reads committed data (prevents dirty reads).
     */
    @Override
    @LogExecutionTime
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    @Cacheable(value = "products")
    public List<ProductDTO> getAllProducts() {
        log.info("Fetching all active products");
        return productRepository.findByActive(true)
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Retrieves a product by ID.
     *
     * @Cacheable(key="#id") — caches per product ID using SpEL. Cache key: "product::1".
     * Propagation.SUPPORTS — joins existing transaction if present; runs without one otherwise.
     */
    @Override
    @LogExecutionTime
    @Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
    @Cacheable(value = "product", key = "#id")
    public ProductDTO getProductById(Long id) {
        log.info("Fetching product with id: {}", id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        return mapToDTO(product);
    }

    /**
     * Updates an existing product.
     *
     * @Caching — combines multiple cache operations on a single method:
     *   @CachePut  — updates the "product" cache entry for this ID after save.
     *   @CacheEvict — invalidates the "products" list cache since it changed.
     */
    @Override
    @LogExecutionTime
    @Caching(
        put    = { @CachePut(value = "product", key = "#id") },
        evict  = { @CacheEvict(value = "products", allEntries = true) }
    )
    public ProductDTO updateProduct(Long id, ProductDTO productDTO) {
        log.info("Updating product id: {}", id);

        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        // Only check for name conflict when the name actually changes
        if (!existing.getName().equals(productDTO.getName())
                && productRepository.findByName(productDTO.getName()).isPresent()) {
            throw new IllegalArgumentException(
                    "A product with name '" + productDTO.getName() + "' already exists.");
        }

        existing.setName(productDTO.getName());
        existing.setDescription(productDTO.getDescription());
        existing.setPrice(productDTO.getPrice());

        Product updated = productRepository.save(existing);
        log.info("Product updated id: {}", updated.getId());
        return mapToDTO(updated);
    }

    /**
     * Permanently deletes a product.
     *
     * @Caching evict — removes both the individual "product" entry and the "products" list.
     * Existence check first provides a clear 404 rather than silent no-op.
     */
    @Override
    @LogExecutionTime
    @Caching(evict = {
        @CacheEvict(value = "product", key = "#id"),
        @CacheEvict(value = "products", allEntries = true)
    })
    public void deleteProduct(Long id) {
        log.info("Deleting product id: {}", id);
        if (!productRepository.existsById(id)) {
            throw new ProductNotFoundException(id);
        }
        productRepository.deleteById(id);
        log.info("Product deleted id: {}", id);
    }

    /**
     * Searches products by partial name (case-insensitive).
     * Not cached — search results are highly variable.
     */
    @Override
    @Transactional(readOnly = true)
    public List<ProductDTO> searchProductsByName(String name) {
        log.info("Searching by name: '{}'", name);
        return productRepository.findByNameContainingIgnoreCase(name)
                .stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    /**
     * Filters products within a price range.
     * Delegates to the custom @Query in ProductRepository.
     */
    @Override
    @Transactional(readOnly = true)
    public List<ProductDTO> getProductsByPriceRange(Double minPrice, Double maxPrice) {
        log.info("Price range filter: [{}, {}]", minPrice, maxPrice);
        return productRepository.findByPriceRange(minPrice, maxPrice)
                .stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    // ---- Private mapping helpers ----

    /** Entity → DTO: safe to expose to the API layer. */
    private ProductDTO mapToDTO(Product p) {
        return ProductDTO.builder()
                .id(p.getId())
                .name(p.getName())
                .description(p.getDescription())
                .price(p.getPrice())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .active(p.getActive())
                .build();
    }

    /** DTO → Entity: ID/timestamps are intentionally excluded (managed by JPA). */
    private Product mapToEntity(ProductDTO dto) {
        return Product.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .price(dto.getPrice())
                .build();
    }
}
