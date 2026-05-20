-- Stock Transfer & Low Stock: stock_transfers, transfer_line_items, item_par_levels, low_stock_alerts

CREATE TABLE IF NOT EXISTS stock_transfers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transfer_number VARCHAR(30) UNIQUE NOT NULL,
    source_outlet_id UUID NOT NULL REFERENCES outlets(id) ON DELETE RESTRICT,
    destination_outlet_id UUID NOT NULL REFERENCES outlets(id) ON DELETE RESTRICT
        CHECK (destination_outlet_id != source_outlet_id),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'DISPATCHED', 'RECEIVED', 'CANCELLED')),
    notes VARCHAR(500),
    created_by UUID REFERENCES users(id),
    dispatched_by UUID REFERENCES users(id),
    dispatched_at TIMESTAMP WITH TIME ZONE,
    received_by UUID REFERENCES users(id),
    received_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_transfers_source ON stock_transfers(source_outlet_id, status);
CREATE INDEX idx_transfers_destination ON stock_transfers(destination_outlet_id, status);
CREATE INDEX idx_transfers_created ON stock_transfers(created_at DESC);

CREATE TABLE IF NOT EXISTS transfer_line_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transfer_id UUID NOT NULL REFERENCES stock_transfers(id) ON DELETE CASCADE,
    item_id UUID NOT NULL REFERENCES items(id) ON DELETE RESTRICT,
    quantity DECIMAL(12,4) NOT NULL,
    received_quantity DECIMAL(12,4) DEFAULT 0,
    unit_cost DECIMAL(12,4),
    notes VARCHAR(200),
    UNIQUE(transfer_id, item_id)
);

CREATE INDEX idx_transfer_lines_transfer ON transfer_line_items(transfer_id);
CREATE INDEX idx_transfer_lines_item ON transfer_line_items(item_id);

CREATE TABLE IF NOT EXISTS item_par_levels (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    item_id UUID NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    outlet_id UUID NOT NULL REFERENCES outlets(id) ON DELETE CASCADE,
    min_level DECIMAL(12,4) NOT NULL,
    max_level DECIMAL(12,4) NOT NULL CHECK (max_level >= min_level),
    reorder_quantity DECIMAL(12,4),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    UNIQUE(item_id, outlet_id)
);

CREATE INDEX idx_par_levels_outlet ON item_par_levels(outlet_id);

CREATE TABLE IF NOT EXISTS low_stock_alerts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    item_id UUID NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    outlet_id UUID NOT NULL REFERENCES outlets(id) ON DELETE CASCADE,
    current_balance DECIMAL(12,4) NOT NULL,
    min_level DECIMAL(12,4) NOT NULL,
    suggested_reorder_qty DECIMAL(12,4),
    alert_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (alert_status IN ('ACTIVE', 'ACKNOWLEDGED', 'RESOLVED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    acknowledged_at TIMESTAMP WITH TIME ZONE,
    resolved_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_low_stock_outlet_status ON low_stock_alerts(outlet_id, alert_status);
CREATE INDEX idx_low_stock_item_outlet ON low_stock_alerts(item_id, outlet_id);
