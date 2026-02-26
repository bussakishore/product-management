package com.example.productmgmt.service;

import com.example.productmgmt.dto.ProductDTO;
import com.example.productmgmt.entity.Product;
import com.example.productmgmt.exception.ProductNotFoundException;
import com.example.productmgmt.repository.ProductRepository;
import com.example.productmgmt.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

/**
 * ProductServiceTest — Service Layer Unit Tests
 *
 * @ExtendWith(MockitoExtension.class) — Integrates Mockito with JUnit 5.
 *   This extension:
 *     1. Processes @Mock and @InjectMocks annotations automatically.
 *     2. Resets mocks between test methods (clean state per test).
 *     3. Validates mock interactions (detects unused stubs by default).
 *   No Spring context is loaded — pure unit testing, extremely fast.
 *
 * @Mock — Creates a Mockito mock object.
 *   All methods return default values (null, 0, empty collections)
 *   unless explicitly stubbed with given().willReturn().
 *
 * @InjectMocks — Creates a real instance of ProductServiceImpl and
 *   injects the @Mock dependencies into it (via constructor, setter, or field injection).
 *   For constructor injection (our design), Mockito uses the @RequiredArgsConstructor
 *   constructor: ProductServiceImpl(productRepository).
 *
 * @Captor — Creates an ArgumentCaptor to capture and inspect arguments passed to mocks.
 *   Used to verify the exact values passed to productRepository.save().
 *
 * Testing approach: Black-box testing of the service contract.
 *   - Stub the repository (the dependency) to return controlled data.
 *   - Call the service method under test.
 *   - Assert on the returned value AND on mock interactions.
 *
 * AssertJ (assertThat()) — Fluent assertions library:
 *   More readable than JUnit's assertEquals: assertThat(actual).isEqualTo(expected)
 *   Provides rich assertions: isNotNull(), contains(), hasSize(), satisfies(), etc.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService Unit Tests")
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    @Captor
    private ArgumentCaptor<Product> productCaptor;

    private Product existingProduct;
    private ProductDTO createRequest;

    @BeforeEach
    void setUp() {
        existingProduct = Product.builder()
                .id(1L)
                .name("Laptop Pro 15")
                .description("High-performance laptop")
                .price(1299.99)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        createRequest = ProductDTO.builder()
                .name("Laptop Pro 15")
                .description("High-performance laptop")
                .price(1299.99)
                .build();
    }

    // ================================================================
    // CREATE
    // ================================================================
    @Nested
    @DisplayName("createProduct()")
    class CreateProductTests {

        /**
         * Tests that createProduct:
         *   1. Checks for duplicate name (findByName returns empty).
         *   2. Builds a Product entity and calls repository.save().
         *   3. Maps the saved entity back to a DTO with the generated ID.
         *
         * ArgumentCaptor captures the Product passed to save().
         * We then inspect the captured argument to verify the mapping was correct.
         */
        @Test
        @DisplayName("should save product and return DTO with generated ID")
        void createProduct_newProduct_savesAndReturnsDTO() {
            // Arrange
            given(productRepository.findByName("Laptop Pro 15")).willReturn(Optional.empty());
            given(productRepository.save(any(Product.class))).willReturn(existingProduct);

            // Act
            ProductDTO result = productService.createProduct(createRequest);

            // Assert on return value
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getName()).isEqualTo("Laptop Pro 15");
            assertThat(result.getPrice()).isEqualTo(1299.99);

            // Verify repository interactions
            then(productRepository).should(times(1)).findByName("Laptop Pro 15");
            then(productRepository).should(times(1)).save(productCaptor.capture());

            // Inspect the entity passed to save() — verifies the DTO→Entity mapping
            Product savedEntity = productCaptor.getValue();
            assertThat(savedEntity.getName()).isEqualTo("Laptop Pro 15");
            assertThat(savedEntity.getPrice()).isEqualTo(1299.99);
            // ID should NOT be set on the transient entity (JPA assigns it on save)
            assertThat(savedEntity.getId()).isNull();
        }

        /**
         * Business rule: duplicate product names are rejected.
         * findByName returns a present Optional → service throws IllegalArgumentException.
         * assertThatThrownBy verifies the exception type and message.
         */
        @Test
        @DisplayName("should throw IllegalArgumentException when product name already exists")
        void createProduct_duplicateName_throwsIllegalArgumentException() {
            // Arrange: simulate existing product with the same name
            given(productRepository.findByName("Laptop Pro 15")).willReturn(Optional.of(existingProduct));

            // Act + Assert: verify exception is thrown
            assertThatThrownBy(() -> productService.createProduct(createRequest))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Laptop Pro 15")
                    .hasMessageContaining("already exists");

            // Verify save() was NEVER called (early return on duplicate check)
            then(productRepository).should(never()).save(any());
        }
    }

    // ================================================================
    // READ — ALL
    // ================================================================
    @Nested
    @DisplayName("getAllProducts()")
    class GetAllProductsTests {

        @Test
        @DisplayName("should return all active products as DTOs")
        void getAllProducts_productsExist_returnsList() {
            Product product2 = Product.builder()
                    .id(2L).name("Keyboard").description("Mechanical").price(149.99).active(true).build();

            given(productRepository.findByActive(true)).willReturn(List.of(existingProduct, product2));

            List<ProductDTO> result = productService.getAllProducts();

            assertThat(result).hasSize(2);
            assertThat(result).extracting(ProductDTO::getName)
                    .containsExactly("Laptop Pro 15", "Keyboard");
            assertThat(result).extracting(ProductDTO::getPrice)
                    .containsExactly(1299.99, 149.99);
        }

        @Test
        @DisplayName("should return empty list when no active products exist")
        void getAllProducts_noProducts_returnsEmptyList() {
            given(productRepository.findByActive(true)).willReturn(List.of());

            List<ProductDTO> result = productService.getAllProducts();

            assertThat(result).isEmpty();
            then(productRepository).should(times(1)).findByActive(true);
        }
    }

    // ================================================================
    // READ — BY ID
    // ================================================================
    @Nested
    @DisplayName("getProductById()")
    class GetProductByIdTests {

        @Test
        @DisplayName("should return product DTO when ID exists")
        void getProductById_existingId_returnsDTO() {
            given(productRepository.findById(1L)).willReturn(Optional.of(existingProduct));

            ProductDTO result = productService.getProductById(1L);

            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getName()).isEqualTo("Laptop Pro 15");
            then(productRepository).should(times(1)).findById(1L);
        }

        /**
         * When findById returns empty, service throws ProductNotFoundException.
         * We verify: (1) the correct exception type, (2) the message contains the ID.
         */
        @Test
        @DisplayName("should throw ProductNotFoundException when ID does not exist")
        void getProductById_nonExistentId_throwsProductNotFoundException() {
            given(productRepository.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> productService.getProductById(99L))
                    .isInstanceOf(ProductNotFoundException.class)
                    .hasMessageContaining("99");
        }
    }

    // ================================================================
    // UPDATE
    // ================================================================
    @Nested
    @DisplayName("updateProduct()")
    class UpdateProductTests {

        @Test
        @DisplayName("should update product fields and return updated DTO")
        void updateProduct_validRequest_updatesAndReturnsDTO() {
            ProductDTO updateRequest = ProductDTO.builder()
                    .name("Laptop Pro 15 v2")
                    .description("Updated description")
                    .price(1099.99)
                    .build();

            Product updatedProduct = Product.builder()
                    .id(1L)
                    .name("Laptop Pro 15 v2")
                    .description("Updated description")
                    .price(1099.99)
                    .active(true)
                    .build();

            given(productRepository.findById(1L)).willReturn(Optional.of(existingProduct));
            given(productRepository.findByName("Laptop Pro 15 v2")).willReturn(Optional.empty());
            given(productRepository.save(any(Product.class))).willReturn(updatedProduct);

            ProductDTO result = productService.updateProduct(1L, updateRequest);

            assertThat(result.getName()).isEqualTo("Laptop Pro 15 v2");
            assertThat(result.getPrice()).isEqualTo(1099.99);
            then(productRepository).should(times(1)).save(any(Product.class));
        }

        @Test
        @DisplayName("should allow update when name is unchanged")
        void updateProduct_sameName_doesNotCheckDuplicate() {
            // Same name as existing — no duplicate check needed
            ProductDTO updateRequest = ProductDTO.builder()
                    .name("Laptop Pro 15") // same as existing
                    .description("New description")
                    .price(999.99)
                    .build();

            Product updated = Product.builder()
                    .id(1L).name("Laptop Pro 15").description("New description").price(999.99).active(true).build();

            given(productRepository.findById(1L)).willReturn(Optional.of(existingProduct));
            given(productRepository.save(any(Product.class))).willReturn(updated);

            ProductDTO result = productService.updateProduct(1L, updateRequest);

            assertThat(result.getDescription()).isEqualTo("New description");
            // findByName should NOT be called since name didn't change
            then(productRepository).should(never()).findByName(any());
        }

        @Test
        @DisplayName("should throw ProductNotFoundException when product to update does not exist")
        void updateProduct_nonExistentId_throwsProductNotFoundException() {
            given(productRepository.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> productService.updateProduct(99L, createRequest))
                    .isInstanceOf(ProductNotFoundException.class);

            then(productRepository).should(never()).save(any());
        }
    }

    // ================================================================
    // DELETE
    // ================================================================
    @Nested
    @DisplayName("deleteProduct()")
    class DeleteProductTests {

        @Test
        @DisplayName("should delete product when ID exists")
        void deleteProduct_existingId_deletesSuccessfully() {
            given(productRepository.existsById(1L)).willReturn(true);
            willDoNothing().given(productRepository).deleteById(1L);

            // void method — no return value to assert, only verify interactions
            assertThatCode(() -> productService.deleteProduct(1L))
                    .doesNotThrowAnyException();

            then(productRepository).should(times(1)).existsById(1L);
            then(productRepository).should(times(1)).deleteById(1L);
        }

        /**
         * existsById returns false → service throws ProductNotFoundException.
         * deleteById should NEVER be called in this case.
         */
        @Test
        @DisplayName("should throw ProductNotFoundException when product to delete does not exist")
        void deleteProduct_nonExistentId_throwsProductNotFoundException() {
            given(productRepository.existsById(99L)).willReturn(false);

            assertThatThrownBy(() -> productService.deleteProduct(99L))
                    .isInstanceOf(ProductNotFoundException.class)
                    .hasMessageContaining("99");

            then(productRepository).should(never()).deleteById(any());
        }
    }

    // ================================================================
    // SEARCH
    // ================================================================
    @Nested
    @DisplayName("searchProductsByName()")
    class SearchProductsTests {

        @Test
        @DisplayName("should return matching products for partial name search")
        void searchProductsByName_matchFound_returnsResults() {
            given(productRepository.findByNameContainingIgnoreCase("laptop"))
                    .willReturn(List.of(existingProduct));

            List<ProductDTO> result = productService.searchProductsByName("laptop");

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getName()).isEqualTo("Laptop Pro 15");
        }

        @Test
        @DisplayName("should return empty list when no products match")
        void searchProductsByName_noMatch_returnsEmptyList() {
            given(productRepository.findByNameContainingIgnoreCase("xyz")).willReturn(List.of());

            List<ProductDTO> result = productService.searchProductsByName("xyz");

            assertThat(result).isEmpty();
        }
    }

    // ================================================================
    // PRICE RANGE
    // ================================================================
    @Nested
    @DisplayName("getProductsByPriceRange()")
    class PriceRangeTests {

        @Test
        @DisplayName("should return products within given price range")
        void getProductsByPriceRange_validRange_returnsFilteredList() {
            given(productRepository.findByPriceRange(100.0, 1500.0))
                    .willReturn(List.of(existingProduct));

            List<ProductDTO> result = productService.getProductsByPriceRange(100.0, 1500.0);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getPrice()).isEqualTo(1299.99);
            then(productRepository).should(times(1)).findByPriceRange(100.0, 1500.0);
        }
    }
}
