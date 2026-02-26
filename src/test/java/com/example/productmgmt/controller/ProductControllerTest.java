package com.example.productmgmt.controller;

import com.example.productmgmt.dto.ProductDTO;
import com.example.productmgmt.exception.GlobalExceptionHandler;
import com.example.productmgmt.exception.ProductNotFoundException;
import com.example.productmgmt.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * ProductControllerTest — Controller Layer Tests using @WebMvcTest
 *
 * @WebMvcTest is a Spring Boot test slice annotation that:
 *   1. Creates an ApplicationContext with ONLY the web layer beans:
 *      @Controller, @RestController, @ControllerAdvice, @JsonComponent,
 *      Filter, WebMvcConfigurer, HandlerMethodArgumentResolver.
 *   2. Does NOT load @Service, @Repository, @Component beans.
 *   3. Auto-configures MockMvc for making simulated HTTP requests.
 *   4. Much faster than @SpringBootTest (no JPA, no embedded server).
 *
 * @WebMvcTest(ProductController.class) — Limits the slice to only
 * ProductController (and its advice: GlobalExceptionHandler).
 *
 * @MockBean — Creates a Mockito mock and registers it as a Spring bean
 * in the test ApplicationContext. ProductService is mocked so we test
 * the controller in isolation without real database calls.
 *
 * MockMvc — Spring's test utility for simulating HTTP requests:
 *   - No real network connections
 *   - Full Spring MVC request processing pipeline (filters, interceptors, etc.)
 *   - Allows verifying status, headers, response body, JSON content
 *
 * ObjectMapper — Jackson's JSON serializer/deserializer, used to convert
 * test objects to JSON strings for request bodies.
 *
 * Test naming convention: methodUnderTest_scenario_expectedResult()
 * @DisplayName provides human-readable test descriptions.
 * @Nested groups related tests for better organization.
 */
@WebMvcTest({ProductController.class, GlobalExceptionHandler.class})
@DisplayName("ProductController Tests")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /** Mocked service — no real implementation loaded */
    @MockBean
    private ProductService productService;

    private ProductDTO sampleProduct;
    private ProductDTO sampleProduct2;

    /**
     * @BeforeEach — Runs before EACH test method.
     * Sets up common test fixtures so each test starts with a clean state.
     * Avoids code duplication and ensures test isolation.
     */
    @BeforeEach
    void setUp() {
        sampleProduct = ProductDTO.builder()
                .id(1L)
                .name("Laptop Pro 15")
                .description("High-performance laptop")
                .price(1299.99)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        sampleProduct2 = ProductDTO.builder()
                .id(2L)
                .name("Wireless Keyboard")
                .description("Mechanical keyboard")
                .price(149.99)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    // ================================================================
    // CREATE — POST /api/v1/products
    // ================================================================
    @Nested
    @DisplayName("POST /api/v1/products - Create Product")
    class CreateProductTests {

        /**
         * Happy path: valid request body → 201 Created with product in body.
         *
         * given(...).willReturn(...) — BDDMockito style stubbing (Behavior-Driven Development):
         *   - given: set up the mock behavior
         *   - when: trigger the action (perform the HTTP request)
         *   - then: verify the outcome
         *
         * any(ProductDTO.class) — matches any ProductDTO argument.
         * Returns sampleProduct when productService.createProduct() is called.
         *
         * perform(post(...)) — sends a POST request via MockMvc.
         * andDo(print())     — prints request/response to console for debugging.
         * andExpect(...)      — asserts on the response.
         *
         * jsonPath("$.success") — JSONPath expression to navigate response JSON:
         *   $ = root, .success = field named "success", [0] = first array element.
         */
        @Test
        @DisplayName("should create product and return 201 when request is valid")
        void createProduct_validRequest_returns201() throws Exception {
            // Arrange: stub the service to return sampleProduct
            given(productService.createProduct(any(ProductDTO.class))).willReturn(sampleProduct);

            ProductDTO request = ProductDTO.builder()
                    .name("Laptop Pro 15")
                    .description("High-performance laptop")
                    .price(1299.99)
                    .build();

            // Act + Assert
            ResultActions result = mockMvc.perform(post("/api/v1/products")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andDo(print());

            result
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", containsString("created")))
                .andExpect(jsonPath("$.data.id", is(1)))
                .andExpect(jsonPath("$.data.name", is("Laptop Pro 15")))
                .andExpect(jsonPath("$.data.price", is(1299.99)));

            // Verify service was called exactly once with the correct argument
            then(productService).should(times(1)).createProduct(any(ProductDTO.class));
        }

        /**
         * Validation failure: blank name → 400 Bad Request with validation errors.
         *
         * @Valid on the controller method parameter triggers Bean Validation.
         * @NotBlank on ProductDTO.name should cause validation to fail.
         * GlobalExceptionHandler catches MethodArgumentNotValidException → 400.
         *
         * We verify the response contains validation error details.
         */
        @Test
        @DisplayName("should return 400 when product name is blank")
        void createProduct_blankName_returns400() throws Exception {
            ProductDTO invalidRequest = ProductDTO.builder()
                    .name("")         // Violates @NotBlank
                    .price(99.99)
                    .build();

            mockMvc.perform(post("/api/v1/products")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(invalidRequest)))
                    .andDo(print())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status", is(400)))
                    .andExpect(jsonPath("$.validationErrors.name", notNullValue()));

            // Service should NEVER be called when validation fails
            then(productService).should(never()).createProduct(any());
        }

        /**
         * Validation failure: null price → 400 Bad Request.
         */
        @Test
        @DisplayName("should return 400 when price is null")
        void createProduct_nullPrice_returns400() throws Exception {
            ProductDTO invalidRequest = ProductDTO.builder()
                    .name("Valid Name")
                    .price(null)      // Violates @NotNull
                    .build();

            mockMvc.perform(post("/api/v1/products")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(invalidRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors.price", notNullValue()));
        }

        /**
         * Duplicate name: service throws IllegalArgumentException → 400.
         */
        @Test
        @DisplayName("should return 400 when product name already exists")
        void createProduct_duplicateName_returns400() throws Exception {
            given(productService.createProduct(any(ProductDTO.class)))
                    .willThrow(new IllegalArgumentException("A product with name 'Laptop Pro 15' already exists."));

            ProductDTO request = ProductDTO.builder()
                    .name("Laptop Pro 15")
                    .price(999.99)
                    .build();

            mockMvc.perform(post("/api/v1/products")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message", containsString("already exists")));
        }
    }

    // ================================================================
    // READ — GET /api/v1/products
    // ================================================================
    @Nested
    @DisplayName("GET /api/v1/products - Get All Products")
    class GetAllProductsTests {

        @Test
        @DisplayName("should return 200 with list of all products")
        void getAllProducts_productsExist_returns200WithList() throws Exception {
            given(productService.getAllProducts()).willReturn(List.of(sampleProduct, sampleProduct2));

            mockMvc.perform(get("/api/v1/products")
                    .accept(MediaType.APPLICATION_JSON))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success", is(true)))
                    .andExpect(jsonPath("$.data", hasSize(2)))
                    .andExpect(jsonPath("$.data[0].name", is("Laptop Pro 15")))
                    .andExpect(jsonPath("$.data[1].name", is("Wireless Keyboard")));
        }

        @Test
        @DisplayName("should return 200 with empty list when no products exist")
        void getAllProducts_noProducts_returns200WithEmptyList() throws Exception {
            given(productService.getAllProducts()).willReturn(List.of());

            mockMvc.perform(get("/api/v1/products"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success", is(true)))
                    .andExpect(jsonPath("$.data", hasSize(0)));
        }
    }

    // ================================================================
    // READ — GET /api/v1/products/{id}
    // ================================================================
    @Nested
    @DisplayName("GET /api/v1/products/{id} - Get Product By ID")
    class GetProductByIdTests {

        @Test
        @DisplayName("should return 200 with product when ID exists")
        void getProductById_existingId_returns200() throws Exception {
            given(productService.getProductById(1L)).willReturn(sampleProduct);

            mockMvc.perform(get("/api/v1/products/1"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success", is(true)))
                    .andExpect(jsonPath("$.data.id", is(1)))
                    .andExpect(jsonPath("$.data.name", is("Laptop Pro 15")))
                    .andExpect(jsonPath("$.data.price", is(1299.99)));
        }

        /**
         * ProductNotFoundException from service → GlobalExceptionHandler → 404.
         * This tests the full exception handling chain.
         */
        @Test
        @DisplayName("should return 404 when product ID does not exist")
        void getProductById_nonExistingId_returns404() throws Exception {
            given(productService.getProductById(99L))
                    .willThrow(new ProductNotFoundException(99L));

            mockMvc.perform(get("/api/v1/products/99"))
                    .andDo(print())
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status", is(404)))
                    .andExpect(jsonPath("$.message", containsString("99")));
        }

        /**
         * Invalid ID type: "abc" cannot be parsed as Long → 400 MethodArgumentTypeMismatch.
         */
        @Test
        @DisplayName("should return 400 when ID is not a number")
        void getProductById_invalidIdType_returns400() throws Exception {
            mockMvc.perform(get("/api/v1/products/abc"))
                    .andExpect(status().isBadRequest());
        }
    }

    // ================================================================
    // UPDATE — PUT /api/v1/products/{id}
    // ================================================================
    @Nested
    @DisplayName("PUT /api/v1/products/{id} - Update Product")
    class UpdateProductTests {

        @Test
        @DisplayName("should return 200 with updated product when request is valid")
        void updateProduct_validRequest_returns200() throws Exception {
            ProductDTO updatedProduct = ProductDTO.builder()
                    .id(1L)
                    .name("Laptop Pro 15 Updated")
                    .description("Updated description")
                    .price(1199.99)
                    .active(true)
                    .build();

            given(productService.updateProduct(eq(1L), any(ProductDTO.class))).willReturn(updatedProduct);

            ProductDTO request = ProductDTO.builder()
                    .name("Laptop Pro 15 Updated")
                    .description("Updated description")
                    .price(1199.99)
                    .build();

            mockMvc.perform(put("/api/v1/products/1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success", is(true)))
                    .andExpect(jsonPath("$.data.name", is("Laptop Pro 15 Updated")))
                    .andExpect(jsonPath("$.data.price", is(1199.99)));

            then(productService).should(times(1)).updateProduct(eq(1L), any(ProductDTO.class));
        }

        @Test
        @DisplayName("should return 404 when updating non-existent product")
        void updateProduct_nonExistentProduct_returns404() throws Exception {
            given(productService.updateProduct(eq(99L), any(ProductDTO.class)))
                    .willThrow(new ProductNotFoundException(99L));

            ProductDTO request = ProductDTO.builder()
                    .name("Test")
                    .price(99.99)
                    .build();

            mockMvc.perform(put("/api/v1/products/99")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound());
        }
    }

    // ================================================================
    // DELETE — DELETE /api/v1/products/{id}
    // ================================================================
    @Nested
    @DisplayName("DELETE /api/v1/products/{id} - Delete Product")
    class DeleteProductTests {

        /**
         * willDoNothing() — Mockito way to stub void methods.
         * deleteProduct() returns void, so we use willDoNothing() to specify
         * it should complete without throwing when called.
         */
        @Test
        @DisplayName("should return 200 when product is deleted successfully")
        void deleteProduct_existingId_returns200() throws Exception {
            willDoNothing().given(productService).deleteProduct(1L);

            mockMvc.perform(delete("/api/v1/products/1"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success", is(true)))
                    .andExpect(jsonPath("$.message", containsString("deleted")));

            then(productService).should(times(1)).deleteProduct(1L);
        }

        @Test
        @DisplayName("should return 404 when deleting non-existent product")
        void deleteProduct_nonExistentId_returns404() throws Exception {
            willThrow(new ProductNotFoundException(99L)).given(productService).deleteProduct(99L);

            mockMvc.perform(delete("/api/v1/products/99"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status", is(404)));
        }
    }

    // ================================================================
    // SEARCH — GET /api/v1/products/search
    // ================================================================
    @Nested
    @DisplayName("GET /api/v1/products/search - Search Products")
    class SearchProductsTests {

        @Test
        @DisplayName("should return matching products for a valid search term")
        void searchProducts_matchFound_returns200WithResults() throws Exception {
            given(productService.searchProductsByName("laptop")).willReturn(List.of(sampleProduct));

            mockMvc.perform(get("/api/v1/products/search")
                    .param("name", "laptop"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data", hasSize(1)))
                    .andExpect(jsonPath("$.data[0].name", is("Laptop Pro 15")));
        }

        @Test
        @DisplayName("should return empty list when no products match search term")
        void searchProducts_noMatch_returns200WithEmptyList() throws Exception {
            given(productService.searchProductsByName("xyz")).willReturn(List.of());

            mockMvc.perform(get("/api/v1/products/search")
                    .param("name", "xyz"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data", hasSize(0)));
        }
    }
}
