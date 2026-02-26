package com.example.productmgmt.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Product — JPA Entity
 *
 * Maps to the "products" table. All boilerplate (getters, setters, builder,
 * constructors) is written explicitly instead of using Lombok, which has
 * compatibility issues on Java 24+.
 *
 * @Entity     : Marks this class as a JPA entity — Hibernate will manage it.
 * @Table      : Specifies the table name and any constraints.
 * @Id         : Primary key field.
 * @GeneratedValue : IDENTITY strategy — the DB auto-increments the ID.
 * @Column     : Customizes column properties (nullable, length, unique).
 * @CreationTimestamp : Hibernate auto-sets this on INSERT.
 * @UpdateTimestamp   : Hibernate auto-updates this on every INSERT/UPDATE.
 *
 * Builder pattern is implemented as a static inner class so we can write:
 *   Product product = Product.builder().name("X").price(10.0).build();
 */
@Entity
@Table(
    name = "products",
    uniqueConstraints = @UniqueConstraint(columnNames = "name", name = "uk_product_name")
)
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "name", nullable = false, length = 100, unique = true)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "price", nullable = false)
    private Double price;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "active", nullable = false)
    private Boolean active = true;

    // ---- JPA requires a no-arg constructor ----
    public Product() {}

    // ---- All-args constructor (used by Builder) ----
    public Product(Long id, String name, String description, Double price,
                   LocalDateTime createdAt, LocalDateTime updatedAt, Boolean active) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.active = (active != null) ? active : true;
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
    public void setCreatedAt(LocalDateTime createdAt){ this.createdAt = createdAt; }
    public void setUpdatedAt(LocalDateTime updatedAt){ this.updatedAt = updatedAt; }
    public void setActive(Boolean active)            { this.active = active; }

    // ---- equals / hashCode based on primary key ----
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Product p)) return false;
        return Objects.equals(id, p.id);
    }

    @Override
    public int hashCode() { return Objects.hash(id); }

    @Override
    public String toString() {
        return "Product{id=" + id + ", name='" + name + "', price=" + price + ", active=" + active + "}";
    }

    // ====================================================================
    // Builder — fluent construction pattern
    // Product.builder().name("Laptop").price(999.0).build()
    // ====================================================================
    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private Long id;
        private String name;
        private String description;
        private Double price;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private Boolean active = true;  // default

        private Builder() {}

        public Builder id(Long id)                       { this.id = id; return this; }
        public Builder name(String name)                 { this.name = name; return this; }
        public Builder description(String description)   { this.description = description; return this; }
        public Builder price(Double price)               { this.price = price; return this; }
        public Builder createdAt(LocalDateTime v)        { this.createdAt = v; return this; }
        public Builder updatedAt(LocalDateTime v)        { this.updatedAt = v; return this; }
        public Builder active(Boolean active)            { this.active = active; return this; }

        public Product build() {
            return new Product(id, name, description, price, createdAt, updatedAt, active);
        }
    }
}
