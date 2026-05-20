-- Stock Movement Ledger: stock_movements table

CREATE TABLE IF NOT EXISTS stock_movements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    item_id UUID NOT NULL REFERENCES items(id) ON DELETE RESTRICT,
    outlet_id UUID NOT NULL REFERENCES outlets(id) ON DELETE RESTRICT,
    movement_type VARCHAR(20) NOT NULL CHECK (movement_type IN ('STOCK_IN', 'STOCK_OUT', 'TRANSFER', 'ADJUSTMENT', 'OPNAME', 'WASTE')),
    quantity DECIMAL(12,4) NOT NULL CHECK (quantity != 0),
    unit_cost DECIMAL(12,4),
    reference_id UUID,
    reference_type VARCHAR(50),
    reason VARCHAR(100),
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_stock_movements_item_outlet ON stock_movements(item_id, outlet_id, created_at DESC);
CREATE INDEX idx_stock_movements_outlet ON stock_movements(outlet_id, created_at DESC);
CREATE INDEX idx_stock_movements_reference ON stock_movements(reference_id);
