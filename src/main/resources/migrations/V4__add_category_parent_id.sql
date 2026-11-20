-- V4: Add parent_id to categories table for hierarchical subcategories
ALTER TABLE categories
    ADD COLUMN parent_id BIGINT NULL,
    ADD CONSTRAINT fk_category_parent FOREIGN KEY (parent_id) REFERENCES categories(id) ON DELETE SET NULL;

CREATE INDEX idx_category_parent ON categories(parent_id);
