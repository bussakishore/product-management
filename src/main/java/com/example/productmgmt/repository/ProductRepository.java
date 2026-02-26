package com.example.productmgmt.repository;

import com.example.productmgmt.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * ProductRepository — Spring Data JPA Repository
 *
 * This interface extends JpaRepository, which is the central Spring Data JPA
 * abstraction for data access. By extending it, we inherit a rich set of
 * CRUD + JPA operations without writing a single line of implementation code.
 *
 * JpaRepository<Entity, IdType> provides:
 *   - save(entity)         : INSERT or UPDATE (merges based on id)
 *   - findById(id)         : SELECT with Optional wrapping
 *   - findAll()            : SELECT * (returns all rows)
 *   - deleteById(id)       : DELETE by primary key
 *   - count()              : SELECT COUNT(*)
 *   - existsById(id)       : SELECT EXISTS (efficient existence check)
 *   - saveAll(list)        : Batch INSERT/UPDATE
 *   - flush()              : Forces pending changes to the database
 *   - ... and more
 *
 * @Repository is optional here (JpaRepository already marks implementations
 * as repositories), but it's included explicitly for clarity and to enable
 * exception translation (converts JPA-specific exceptions to Spring's
 * DataAccessException hierarchy).
 *
 * Spring Data JPA uses method name parsing to generate JPQL queries automatically.
 * For example: findByName(String name) → SELECT p FROM Product p WHERE p.name = :name
 *
 * For complex queries, @Query allows writing JPQL or native SQL directly.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Derived Query Method — Spring Data parses the method name to generate SQL.
     * Method name convention: findBy + PropertyName
     * Generated JPQL: SELECT p FROM Product p WHERE p.name = ?1
     *
     * Returns Optional<Product> — preferred over returning null for absent values.
     * Forces callers to explicitly handle the empty case.
     *
     * @param name the exact product name to search for (case-sensitive)
     * @return Optional containing the product if found, empty otherwise
     */
    Optional<Product> findByName(String name);

    /**
     * Derived Query — finds all active products.
     * Generated JPQL: SELECT p FROM Product p WHERE p.active = ?1
     *
     * @param active true to find active products, false for inactive
     * @return list of products matching the active status
     */
    List<Product> findByActive(Boolean active);

    /**
     * Derived Query — case-insensitive partial name search.
     * "Containing" maps to SQL LIKE '%value%'.
     * "IgnoreCase" applies UPPER() or LOWER() transformation in JPQL.
     * Generated JPQL: SELECT p FROM Product p WHERE UPPER(p.name) LIKE UPPER(?1)
     *
     * @param name partial name fragment to search for
     * @return list of products whose names contain the given fragment
     */
    List<Product> findByNameContainingIgnoreCase(String name);

    /**
     * @Query — explicit JPQL query for price range filtering.
     * JPQL operates on entity class names and field names (not table/column names).
     * @Param binds the method parameter to the named parameter in the query string.
     *
     * This is preferred over complex derived method names like:
     *   findByPriceGreaterThanEqualAndPriceLessThanEqual(...)
     *
     * @param minPrice minimum price bound (inclusive)
     * @param maxPrice maximum price bound (inclusive)
     * @return list of products within the price range, ordered by price ascending
     */
    @Query("SELECT p FROM Product p WHERE p.price >= :minPrice AND p.price <= :maxPrice ORDER BY p.price ASC")
    List<Product> findByPriceRange(@Param("minPrice") Double minPrice, @Param("maxPrice") Double maxPrice);

    /**
     * @Query with nativeQuery=true — uses raw SQL instead of JPQL.
     * Useful when you need database-specific SQL features (window functions,
     * CTEs, JSON operators, etc.) not supported by standard JPQL.
     * Note: column names and table names must match the actual DB schema.
     *
     * @param name the product name to check
     * @return true if a product with that name exists, false otherwise
     */
    @Query(value = "SELECT CASE WHEN COUNT(p) > 0 THEN TRUE ELSE FALSE END FROM products p WHERE p.name = :name",
           nativeQuery = true)
    boolean existsByNameNative(@Param("name") String name);

    /**
     * @Modifying — marks this @Query as a DML operation (UPDATE/DELETE).
     * Without @Modifying, Spring Data throws an exception because SELECT is assumed.
     *
     * This performs a soft-delete: sets the 'active' flag to false
     * instead of physically removing the row, preserving data history.
     *
     * @Transactional on the method (or at service layer) is required for @Modifying queries.
     *
     * @param id the product ID to soft-delete
     */
    @Modifying
    @Query("UPDATE Product p SET p.active = false WHERE p.id = :id")
    void softDeleteById(@Param("id") Long id);

    /**
     * Counts only active products.
     * Spring Data derives: SELECT COUNT(p) FROM Product p WHERE p.active = :active
     *
     * @param active the active status to count
     * @return count of products matching the active status
     */
    long countByActive(Boolean active);
}
