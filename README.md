# Product Management API

A comprehensive Spring Boot 3.2 application demonstrating enterprise Java concepts through a simple Product CRUD API.

## Quick Start

### Prerequisites
- Java 21+
- Maven 3.8+

### Run the Application
```bash
cd product-management
mvn spring-boot:run
```
The application starts on **http://localhost:8080** (dev profile with H2 database).

### Access Points
| URL | Description |
|-----|-------------|
| http://localhost:8080 | Frontend UI (Single Page App) |
| http://localhost:8080/swagger-ui.html | Swagger / OpenAPI UI |
| http://localhost:8080/h2-console | H2 Database Console (JDBC URL: `jdbc:h2:mem:productdb`) |
| http://localhost:8080/actuator/health | Health check |
| http://localhost:8080/actuator/info | App info |
| http://localhost:8080/actuator/metrics | Metrics |

### Run Tests
```bash
mvn test
```

### Run with Production Profile
```bash
# Set required environment variables first:
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=productdb
export DB_USERNAME=postgres
export DB_PASSWORD=yourpassword

mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

## REST API Endpoints

| Method | URL | Description |
|--------|-----|-------------|
| GET | `/api/v1/products` | Get all products |
| GET | `/api/v1/products/{id}` | Get product by ID |
| POST | `/api/v1/products` | Create new product |
| PUT | `/api/v1/products/{id}` | Update product |
| DELETE | `/api/v1/products/{id}` | Delete product |
| GET | `/api/v1/products/search?name=` | Search by name |
| GET | `/api/v1/products/price-range?min=&max=` | Filter by price |

### Sample Request — Create Product
```bash
curl -X POST http://localhost:8080/api/v1/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Gaming Mouse","description":"High DPI mouse","price":79.99}'
```

## Spring Boot Concepts Demonstrated

| Concept | Where Used |
|---------|-----------|
| `@SpringBootApplication`, `@EnableCaching` | `ProductManagementApplication` |
| `@RestController`, all HTTP method annotations | `ProductController` |
| `@Valid`, `@RequestBody`, `@PathVariable`, `@RequestParam` | `ProductController` |
| `@Service`, `@Transactional`, `@Cacheable`, `@CacheEvict`, `@CachePut` | `ProductServiceImpl` |
| `@Repository`, `JpaRepository`, `@Query`, `@Modifying` | `ProductRepository` |
| `@Entity`, `@Table`, `@Id`, `@GeneratedValue`, `@Column` | `Product` |
| `@CreationTimestamp`, `@UpdateTimestamp` | `Product` |
| `@Aspect`, `@Around`, `@Before`, `@After`, `@AfterReturning`, `@Pointcut` | `LoggingAspect` |
| Custom annotation | `@LogExecutionTime` |
| `@ControllerAdvice`, `@ExceptionHandler` | `GlobalExceptionHandler` |
| `@Configuration`, `@Bean`, `@Profile` | `AppConfig` |
| `@ConfigurationProperties` | `AppConfig.AppProperties` |
| `@Value` | `AppConfig`, `OpenApiConfig` |
| Bean Validation (`@NotBlank`, `@NotNull`, `@Size`, `@Positive`) | `ProductDTO` |
| `@WebMvcTest`, `@MockBean`, `MockMvc` | `ProductControllerTest` |
| `@ExtendWith(MockitoExtension)`, `@Mock`, `@InjectMocks` | `ProductServiceTest` |
| `@DataJpaTest`, `TestEntityManager` | `ProductRepositoryTest` |
| Spring Actuator | `application.properties` |

## Project Structure
```
src/main/java/com/example/productmgmt/
├── ProductManagementApplication.java   # Entry point
├── annotation/
│   └── LogExecutionTime.java           # Custom AOP marker annotation
├── aop/
│   └── LoggingAspect.java              # AOP aspect with all advice types
├── config/
│   ├── AppConfig.java                  # @Bean, @ConfigurationProperties, @Profile
│   ├── OpenApiConfig.java              # Swagger/OpenAPI customization
│   └── WebConfig.java                  # CORS configuration
├── controller/
│   └── ProductController.java          # REST endpoints
├── dto/
│   ├── ProductDTO.java                 # Request/Response DTO with validation
│   └── ApiResponse.java               # Generic response envelope
├── entity/
│   └── Product.java                    # JPA entity
├── exception/
│   ├── ProductNotFoundException.java   # Custom exception
│   ├── ErrorResponse.java              # Error payload
│   └── GlobalExceptionHandler.java     # @ControllerAdvice
├── repository/
│   └── ProductRepository.java          # Spring Data JPA repository
└── service/
    ├── ProductService.java             # Interface
    └── impl/ProductServiceImpl.java    # Implementation
```
