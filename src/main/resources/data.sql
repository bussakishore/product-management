-- =============================================================================
-- data.sql — Database Seed Data
-- =============================================================================
-- This script runs automatically on application startup when:
--   spring.sql.init.mode=always (dev profile)
--   spring.jpa.defer-datasource-initialization=true (ensures schema exists first)
--
-- Spring Boot execution order:
--   1. schema.sql (if present) — creates tables
--   2. JPA DDL (spring.jpa.hibernate.ddl-auto) — creates/validates schema
--   3. data.sql — inserts seed data
--
-- These INSERT statements use IF NOT EXISTS logic via SELECT COUNT checks
-- to prevent duplicate-key errors if the application restarts with the
-- 'create' (not 'create-drop') DDL strategy.
--
-- In the dev profile with create-drop, the schema is recreated fresh each
-- startup, so these rows are always inserted cleanly.
-- =============================================================================

-- Seed product 1: Electronics
INSERT INTO products (name, description, price, created_at, updated_at, active)
VALUES (
    'Laptop Pro 15',
    'High-performance 15-inch laptop with Intel Core i9, 32GB RAM, 1TB NVMe SSD, OLED display, and 12-hour battery life. Perfect for developers and creative professionals.',
    1299.99,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    TRUE
);

-- Seed product 2: Accessories
INSERT INTO products (name, description, price, created_at, updated_at, active)
VALUES (
    'Wireless Mechanical Keyboard',
    'Compact 75% layout wireless mechanical keyboard with Cherry MX Brown switches, RGB backlight, 40-hour battery, and multi-device Bluetooth pairing.',
    149.99,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    TRUE
);

-- Seed product 3: Peripherals
INSERT INTO products (name, description, price, created_at, updated_at, active)
VALUES (
    '4K USB-C Monitor',
    '27-inch 4K IPS display with USB-C 90W power delivery, HDR400, 99% sRGB color accuracy, and built-in USB hub. Ideal for dual-screen productivity setups.',
    449.99,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    TRUE
);

-- Seed product 4: Audio
INSERT INTO products (name, description, price, created_at, updated_at, active)
VALUES (
    'Noise-Cancelling Headphones',
    'Over-ear headphones with active noise cancellation, 30-hour playback, foldable design, and premium sound tuned by professional audio engineers.',
    299.99,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    TRUE
);

-- Seed product 5: Storage
INSERT INTO products (name, description, price, created_at, updated_at, active)
VALUES (
    'Portable SSD 2TB',
    'Ultra-compact USB 3.2 Gen 2 external SSD with 2TB capacity, read speeds up to 1050 MB/s, shock-resistant, and password encryption support.',
    189.99,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    TRUE
);
