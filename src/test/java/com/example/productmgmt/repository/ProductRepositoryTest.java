package com.example.productmgmt.repository;

import com.example.productmgmt.entity.Product;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

/**
 * ProductRepositoryTest — Repository Layer Tests using @DataJpaTest
 *
 * @DataJpaTest is a Spring Boot test slice for JPA-related tests:
 *   1. Configures an in-memory H2 database (separate from your main DB).
 *   2. Scans for @Entity classes and configures Spring Data repositories.
 *   3. Does NOT load @Service, @Controller, @Component beans.
 *   4. Wraps each test in a transaction and rolls it back after completion,
 *      ensuring test isolation (no data leaks between tests).
 *   5. Provides TestEntityManager — a test-friendly JPA EntityManager wrapper.
 *
 * @ActiveProfiles("test") — Activates the "test" profile so that
 *   application-test.properties would be loaded (if it existed).
 *   Also prevents the "dev" profile's data.sql from running during tests.
 *
 * TestEntityManager:
 *   A JPA EntityManager wrapper that provides test-specific operations:
 *   - persist(entity): Saves entity and immediately flushes to DB.
 *   - find(Class, id): Retrieves entity by primary key.
 *   - flush(): Forces pending changes to be written to DB (synchronizes persistence context with DB).
 *   - clear(): Clears the persistence context (evicts all entities from first-level cache).
 *
 * flush() + clear() pattern (important!):
 *   After persisting test data, calling em.flush().clear() ensures:
 *   1. flush(): Data is written to the in-memory H2 DB (not just in Hibernate's cache).
 *   2. clear(): Hibernate's first-level cache is emptied.
 *   Without clear(), subsequent findById() calls would return the cached entity
 *   from memory rather than actually querying the database — making the test less meaningful.
 *
 * AssertJ: The preferred assertion library in Spring Boot projects.
 *   assertThat(value).isPresent() → better than assertTrue(value.isPresent())
 *   More readable and provides descriptive failure messages.
 */
@DataJpaTest
@ActiveProfiles("test")
@DisplayName("ProductRepository Tests")
class ProductRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ProductRepository productRepository;

    private Product savedProduct1;
    private Product savedProduct2;

    /**
     * Persist test data before each test.
     * The @DataJpaTest transaction ensures all this data is rolled back after each test.
     */
    @BeforeEach
    void setUp() {
        // Build transient entities (no ID yet)
        Product product1 = Product.builder()
                .name("Laptop Pro 15")
                .description("High-performance laptop")
                .price(1299.99)
                .active(true)
                .build();

        Product product2 = Product.builder()
                .name("Wireless Keyboard")
                .description("Mechanical keyboard")
                .price(149.99)
                .active(true)
                .build();

        Product inactiveProduct = Product.builder()
                .name("Old Monitor")
                .description("Discontinued")
                .price(199.99)
                .active(false)
                .build();

        // persist() saves the entity and returns the managed (ID-assigned) entity
        savedProduct1 = entityManager.persist(product1);
        savedProduct2 = entityManager.persist(product2);
        entityManager.persist(inactiveProduct);

        // flush() writes to DB; clear() evicts from first-level cache
        // This ensures subsequent queries hit the actual database
        entityManager.flush();
        entityManager.clear();
    }

    // ================================================================
    // JpaRepository Inherited Methods
    // ================================================================
    @Nested
    @DisplayName("Inherited JpaRepository Operations")
    class InheritedJpaOperationsTests {

        /**
         * Tests the inherited findById() method.
         * Returns Optional<Product> — we verify it's present and has correct data.
         */
        @Test
        @DisplayName("findById should return product when ID exists")
        void findById_existingId_returnsProduct() {
            Optional<Product> result = productRepository.findById(savedProduct1.getId());

            assertThat(result).isPresent();
            assertThat(result.get().getName()).isEqualTo("Laptop Pro 15");
            assertThat(result.get().getPrice()).isEqualTo(1299.99);
        }

        @Test
        @DisplayName("findById should return empty Optional when ID does not exist")
        void findById_nonExistentId_returnsEmptyOptional() {
            Optional<Product> result = productRepository.findById(9999L);
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("findAll should return all products (active and inactive)")
        void findAll_returnsAllProducts() {
            List<Product> all = productRepository.findAll();
            // setUp() persisted 3 products (2 active + 1 inactive)
            assertThat(all).hasSize(3);
        }

        /**
         * Tests save() for UPDATE: load existing entity, modify, save again.
         * JPA detects the entity is managed (has an ID) and issues UPDATE.
         */
        @Test
        @DisplayName("save should update existing product")
        void save_existingProduct_updatesRecord() {
            Product product = productRepository.findById(savedProduct1.getId()).orElseThrow();
            product.setPrice(999.99);

            Product updated = productRepository.save(product);
            entityManager.flush();
            entityManager.clear();

            Product fromDb = productRepository.findById(savedProduct1.getId()).orElseThrow();
            assertThat(fromDb.getPrice()).isEqualTo(999.99);
        }

        @Test
        @DisplayName("deleteById should remove product from database")
        void deleteById_existingId_removesProduct() {
            productRepository.deleteById(savedProduct1.getId());
            entityManager.flush();

            Optional<Product> result = productRepository.findById(savedProduct1.getId());
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("existsById should return true for existing product")
        void existsById_existingId_returnsTrue() {
            assertThat(productRepository.existsById(savedProduct1.getId())).isTrue();
        }

        @Test
        @DisplayName("existsById should return false for non-existent product")
        void existsById_nonExistentId_returnsFalse() {
            assertThat(productRepository.existsById(9999L)).isFalse();
        }

        @Test
        @DisplayName("count should return total number of products")
        void count_returnsCorrectCount() {
            assertThat(productRepository.count()).isEqualTo(3);
        }
    }

    // ================================================================
    // Derived Query Methods
    // ================================================================
    @Nested
    @DisplayName("Derived Query Methods")
    class DerivedQueryTests {

        @Test
        @DisplayName("findByName should return product when name matches exactly")
        void findByName_exactMatch_returnsProduct() {
            Optional<Product> result = productRepository.findByName("Laptop Pro 15");

            assertThat(result).isPresent();
            assertThat(result.get().getId()).isEqualTo(savedProduct1.getId());
        }

        @Test
        @DisplayName("findByName should return empty when name does not match")
        void findByName_noMatch_returnsEmpty() {
            Optional<Product> result = productRepository.findByName("Non-existent Product");
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("findByActive(true) should return only active products")
        void findByActive_true_returnsOnlyActiveProducts() {
            List<Product> active = productRepository.findByActive(true);

            assertThat(active).hasSize(2);
            assertThat(active).extracting(Product::getName)
                    .containsExactlyInAnyOrder("Laptop Pro 15", "Wireless Keyboard");
            // Verify no inactive products in result
            assertThat(active).allMatch(Product::getActive);
        }

        @Test
        @DisplayName("findByActive(false) should return only inactive products")
        void findByActive_false_returnsOnlyInactiveProducts() {
            List<Product> inactive = productRepository.findByActive(false);

            assertThat(inactive).hasSize(1);
            assertThat(inactive.get(0).getName()).isEqualTo("Old Monitor");
        }

        /**
         * findByNameContainingIgnoreCase: partial, case-insensitive search.
         * "lap" should match "Laptop Pro 15".
         * "LAP" should also match (ignoreCase).
         */
        @Test
        @DisplayName("findByNameContainingIgnoreCase should find partial case-insensitive matches")
        void findByNameContainingIgnoreCase_partialMatch_returnsResults() {
            List<Product> results = productRepository.findByNameContainingIgnoreCase("lap");
            assertThat(results).hasSize(1);
            assertThat(results.get(0).getName()).isEqualTo("Laptop Pro 15");
        }

        @Test
        @DisplayName("findByNameContainingIgnoreCase should be case-insensitive")
        void findByNameContainingIgnoreCase_upperCase_returnsResults() {
            List<Product> results = productRepository.findByNameContainingIgnoreCase("LAP");
            assertThat(results).hasSize(1);
        }

        @Test
        @DisplayName("countByActive should return correct count for active/inactive status")
        void countByActive_returnsCorrectCount() {
            assertThat(productRepository.countByActive(true)).isEqualTo(2);
            assertThat(productRepository.countByActive(false)).isEqualTo(1);
        }
    }

    // ================================================================
    // Custom @Query Methods
    // ================================================================
    @Nested
    @DisplayName("Custom @Query Methods")
    class CustomQueryTests {

        /**
         * Tests the JPQL @Query for price range filtering.
         * Products: Laptop ($1299.99), Keyboard ($149.99), Old Monitor ($199.99).
         * Price range [100, 500] should return Keyboard and Old Monitor.
         */
        @Test
        @DisplayName("findByPriceRange should return products in given price range ordered by price")
        void findByPriceRange_validRange_returnsFilteredAndSortedProducts() {
            List<Product> results = productRepository.findByPriceRange(100.0, 500.0);

            assertThat(results).hasSize(2);
            // Should be ordered by price ASC: Keyboard ($149.99) then Old Monitor ($199.99)
            assertThat(results.get(0).getPrice()).isLessThan(results.get(1).getPrice());
            assertThat(results).extracting(Product::getName)
                    .containsExactly("Wireless Keyboard", "Old Monitor");
        }

        @Test
        @DisplayName("findByPriceRange should return empty when no products match range")
        void findByPriceRange_noMatch_returnsEmptyList() {
            List<Product> results = productRepository.findByPriceRange(5000.0, 9999.0);
            assertThat(results).isEmpty();
        }

        @Test
        @DisplayName("findByPriceRange should be inclusive of boundary values")
        void findByPriceRange_exactBoundary_includesProduct() {
            // Exact price match should be included (price >= 1299.99 AND price <= 1299.99)
            List<Product> results = productRepository.findByPriceRange(1299.99, 1299.99);
            assertThat(results).hasSize(1);
            assertThat(results.get(0).getName()).isEqualTo("Laptop Pro 15");
        }

        /**
         * Tests the native SQL query for name existence check.
         */
        @Test
        @DisplayName("existsByNameNative should return true when product with name exists")
        void existsByNameNative_existingName_returnsTrue() {
            boolean exists = productRepository.existsByNameNative("Laptop Pro 15");
            assertThat(exists).isTrue();
        }

        @Test
        @DisplayName("existsByNameNative should return false when product with name does not exist")
        void existsByNameNative_nonExistentName_returnsFalse() {
            boolean exists = productRepository.existsByNameNative("NonExistent Product");
            assertThat(exists).isFalse();
        }
    }

    // ================================================================
    // Entity Persistence & Auditing
    // ================================================================
    @Nested
    @DisplayName("Entity Auditing & Constraints")
    class EntityAuditingTests {

        /**
         * Verifies that @CreationTimestamp and @UpdateTimestamp are automatically populated.
         * The test saves a new product and checks that the timestamps are set.
         */
        @Test
        @DisplayName("createdAt and updatedAt should be automatically populated on save")
        void save_newProduct_setsAuditTimestamps() {
            Product newProduct = Product.builder()
                    .name("Brand New Product")
                    .description("Test")
                    .price(99.99)
                    .build();

            Product saved = productRepository.save(newProduct);
            entityManager.flush();

            assertThat(saved.getCreatedAt()).isNotNull();
            assertThat(saved.getUpdatedAt()).isNotNull();
        }

        /**
         * Verifies the default active status is true (set by @Builder.Default).
         */
        @Test
        @DisplayName("new product should have active=true by default")
        void save_newProduct_defaultsActiveToTrue() {
            Product product = Product.builder()
                    .name("Default Active Product")
                    .price(50.0)
                    .build();

            Product saved = entityManager.persist(product);
            entityManager.flush();
            entityManager.clear();

            Product fromDb = productRepository.findById(saved.getId()).orElseThrow();
            assertThat(fromDb.getActive()).isTrue();
        }

        /**
         * Tests the saveAll() batch insert inherited from JpaRepository.
         */
        @Test
        @DisplayName("saveAll should persist multiple products in batch")
        void saveAll_multipleProducts_persistsAll() {
            List<Product> batch = List.of(
                    Product.builder().name("Batch Product 1").price(10.0).build(),
                    Product.builder().name("Batch Product 2").price(20.0).build(),
                    Product.builder().name("Batch Product 3").price(30.0).build()
            );

            List<Product> saved = productRepository.saveAll(batch);
            entityManager.flush();

            assertThat(saved).hasSize(3);
            assertThat(saved).allMatch(p -> p.getId() != null);
        }
    }
}
