-- V10: Cost Control - Recipe and Sales Entry tables
-- Creates tables for recipes, recipe line items, and manual sales entries (demo POS boundary)

CREATE TABLE recipes (
    id UUID PRIMARY KEY,
    outlet_id UUID NOT NULL,
    name VARCHAR(200) NOT NULL,
    category VARCHAR(30) NOT NULL,
    selling_price DECIMAL(12,2) NOT NULL CHECK (selling_price > 0),
    yield_quantity DECIMAL(10,4) NOT NULL CHECK (yield_quantity > 0),
    yield_unit VARCHAR(30) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE recipe_line_items (
    id UUID PRIMARY KEY,
    recipe_id UUID NOT NULL REFERENCES recipes(id),
    item_id UUID NOT NULL,
    quantity DECIMAL(10,4) NOT NULL CHECK (quantity > 0),
    unit VARCHAR(30) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true
);

CREATE TABLE sales_entries (
    id UUID PRIMARY KEY,
    outlet_id UUID NOT NULL,
    recipe_id UUID NOT NULL REFERENCES recipes(id),
    quantity_sold DECIMAL(10,4) NOT NULL CHECK (quantity_sold > 0),
    sale_date DATE NOT NULL,
    created_at TIMESTAMP DEFAULT NOW()
);

-- Indexes
CREATE INDEX idx_recipes_outlet_active ON recipes(outlet_id, is_active);
CREATE INDEX idx_recipe_lines_recipe ON recipe_line_items(recipe_id);
CREATE INDEX idx_recipe_lines_item ON recipe_line_items(item_id);
CREATE INDEX idx_sales_outlet_date ON sales_entries(outlet_id, sale_date);
CREATE INDEX idx_sales_recipe ON sales_entries(recipe_id);
