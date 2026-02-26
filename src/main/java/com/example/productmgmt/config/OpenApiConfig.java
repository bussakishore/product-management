package com.example.productmgmt.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenApiConfig — Swagger / OpenAPI 3 Configuration
 *
 * Springdoc OpenAPI auto-generates API documentation by scanning @RestController
 * classes and their annotations (@GetMapping, @PostMapping, @RequestBody, etc.).
 *
 * This configuration class customizes the OpenAPI metadata displayed in Swagger UI:
 *   - API title, description, version
 *   - Contact information
 *   - License details
 *   - Server URLs (different per environment)
 *
 * Access points after application startup:
 *   - Swagger UI:      http://localhost:8080/swagger-ui.html
 *   - OpenAPI JSON:    http://localhost:8080/v3/api-docs
 *   - OpenAPI YAML:    http://localhost:8080/v3/api-docs.yaml
 *
 * Springdoc also supports:
 *   - @Operation — describes an individual API endpoint
 *   - @ApiResponse — documents possible HTTP responses
 *   - @Parameter — documents path/query parameters
 *   - @Schema — documents request/response model fields
 *   (These are used in ProductController and ProductDTO)
 */
@Configuration
public class OpenApiConfig {

    @Value("${app.name:Product Management API}")
    private String appName;

    @Value("${app.version:1.0.0}")
    private String appVersion;

    @Value("${app.description:Spring Boot Product Management REST API}")
    private String appDescription;

    /**
     * Defines the OpenAPI metadata bean that Springdoc uses to populate Swagger UI.
     *
     * OpenAPI.info()     — metadata about the API
     * OpenAPI.servers()  — base URLs for each environment
     * Contact            — developer/team contact details
     * License            — licensing information
     *
     * @return configured OpenAPI instance
     */
    /**
     * Defines the OpenAPI metadata bean including JWT Bearer security scheme.
     *
     * SecurityScheme with type=HTTP and scheme=bearer adds an "Authorize" button
     * to Swagger UI where users can paste their JWT token. After authorizing,
     * Swagger UI will automatically include "Authorization: Bearer <token>" on
     * every "Try it out" request.
     *
     * SecurityRequirement — applies the "bearerAuth" scheme globally so all
     * endpoints in Swagger UI show the lock icon and require authorization.
     */
    @Bean
    public OpenAPI customOpenAPI() {
        final String securitySchemeName = "bearerAuth";
        return new OpenAPI()
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName, new SecurityScheme()
                                .name(securitySchemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Enter your JWT token (obtained from POST /api/auth/login)")))
                .info(new Info()
                        .title(appName)
                        .version(appVersion)
                        .description(appDescription + "\n\n" +
                                "## Features\n" +
                                "- Full CRUD for Products\n" +
                                "- Spring AOP logging\n" +
                                "- Spring Cache with eviction\n" +
                                "- Bean Validation\n" +
                                "- Spring Actuator monitoring")
                        .contact(new Contact()
                                .name("Development Team")
                                .email("dev@example.com")
                                .url("https://github.com/example/product-management"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Local Development Server"),
                        new Server()
                                .url("https://api.example.com")
                                .description("Production Server")));
    }
}
