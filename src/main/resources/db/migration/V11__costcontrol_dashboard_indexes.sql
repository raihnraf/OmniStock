-- V11: Cost Control - Dashboard query performance indexes

-- Daily food cost: filter by outlet + movement type + date
CREATE INDEX IF NOT EXISTS idx_stock_movements_dashboard
    ON stock_movements (outlet_id, movement_type, created_at)
    WHERE movement_type IN ('STOCK_OUT', 'WASTE', 'ADJUSTMENT');

-- Purchase trend: filter by outlet + date
CREATE INDEX IF NOT EXISTS idx_goods_receipts_dashboard
    ON goods_receipt (outlet_id, created_at);

-- Sales entry: filter by outlet + recipe + date
CREATE INDEX IF NOT EXISTS idx_sales_entries_dashboard
    ON sales_entries (outlet_id, recipe_id, sale_date);

-- Recipe lookup by ingredient (for cache invalidation)
CREATE INDEX IF NOT EXISTS idx_recipe_line_items_item_lookup
    ON recipe_line_items (item_id) WHERE is_active = true;

-- Outlet comparison: active outlets
CREATE INDEX IF NOT EXISTS idx_outlets_active
    ON outlets (is_active) WHERE is_active = true;
