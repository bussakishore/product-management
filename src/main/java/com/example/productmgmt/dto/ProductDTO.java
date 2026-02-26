package com.example.productmgmt.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

/**
 * ProductDTO — Data Transfer Object
 *
 * Decouples the API contract from the internal JPA entity.
 * Bean Validation annotations are applied here and triggered via @Valid in the controller.
 *
 * @NotBlank : fails if null, empty, or whitespace-only.
 * @Size     : validates string length bounds.
 * @NotNull  : fails if null (allows empty strings, unlike @NotBlank).
 * @Positive : value must be strictly > 0.
 *
 * @Schema : Springdoc annotation that populates Swagger UI with descriptions/examples.
 */
@Schema(description = "Data Transfer Object representing a product")
public class ProductDTO {

    @Schema(description = "Unique identifier (auto-generated)", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @NotBlank(message = "Product name must not be blank")
    @Size(min = 2, max = 100, message = "Product name must be between 2 and 100 characters")
    @Schema(description = "Name of the product", example = "Laptop Pro 15")
    private String name;

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    @Schema(description = "Detailed description", example = "High-performance laptop with 32GB RAM")
    private String description;

    @NotNull(message = "Price must not be null")
    @Positive(message = "Price must be a positive value")
    @Schema(description = "Price in USD", example = "1299.99")
    private Double price;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime createdAt;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime updatedAt;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Boolean active;

    // ---- No-arg constructor (required by Jackson for JSON deserialization) ----
    public ProductDTO() {}

    // ---- All-args constructor ----
    public ProductDTO(Long id, String name, String description, Double price,
                      LocalDateTime createdAt, LocalDateTime updatedAt, Boolean active) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.active = active;
    }

    // ---- Getters ----
    public Long getId()                  { return id; }
    public String getName()              { return name; }
    public String getDescription()       { return description; }
    public Double getPrice()             { return price; }
    public LocalDateTime getCreatedAt()  { return createdAt; }
    public LocalDateTime getUpdatedAt()  { return updatedAt; }
    public Boolean getActive()           { return active; }

    // ---- Setters ----
    public void setId(Long id)                       { this.id = id; }
    public void setName(String name)                 { this.name = name; }
    public void setDescription(String description)   { this.description = description; }
    public void setPrice(Double price)               { this.price = price; }
    public void setCreatedAt(LocalDateTime v)        { this.createdAt = v; }
    public void setUpdatedAt(LocalDateTime v)        { this.updatedAt = v; }
    public void setActive(Boolean active)            { this.active = active; }

    @Override
    public String toString() {
        return "ProductDTO{id=" + id + ", name='" + name + "', price=" + price + "}";
    }

    // ====================================================================
    // Builder
    // ====================================================================
    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private Long id;
        private String name;
        private String description;
        private Double price;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private Boolean active;

        private Builder() {}

        public Builder id(Long id)                       { this.id = id; return this; }
        public Builder name(String name)                 { this.name = name; return this; }
        public Builder description(String description)   { this.description = description; return this; }
        public Builder price(Double price)               { this.price = price; return this; }
        public Builder createdAt(LocalDateTime v)        { this.createdAt = v; return this; }
        public Builder updatedAt(LocalDateTime v)        { this.updatedAt = v; return this; }
        public Builder active(Boolean active)            { this.active = active; return this; }

        public ProductDTO build() {
            return new ProductDTO(id, name, description, price, createdAt, updatedAt, active);
        }
    }
}
