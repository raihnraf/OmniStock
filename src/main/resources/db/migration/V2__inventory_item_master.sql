-- Item Master: items, item_units, unit_conversions

CREATE TABLE IF NOT EXISTS items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    outlet_id UUID NOT NULL REFERENCES outlets(id) ON DELETE RESTRICT,
    category VARCHAR(50) NOT NULL,
    name VARCHAR(200) NOT NULL,
    code VARCHAR(50) NOT NULL,
    description TEXT,
    base_unit VARCHAR(30) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    UNIQUE(code, outlet_id)
);

CREATE INDEX idx_items_outlet_active ON items(outlet_id, is_active);

CREATE TABLE IF NOT EXISTS item_units (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    item_id UUID NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    unit_name VARCHAR(30) NOT NULL,
    unit_type VARCHAR(20) NOT NULL,
    factor_to_base DECIMAL(12,6) NOT NULL,
    UNIQUE(item_id, unit_name)
);

CREATE TABLE IF NOT EXISTS unit_conversions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    item_id UUID NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    from_unit VARCHAR(30) NOT NULL,
    to_unit VARCHAR(30) NOT NULL,
    factor DECIMAL(12,6) NOT NULL,
    UNIQUE(item_id, from_unit, to_unit)
);

CREATE INDEX idx_unit_conversions_item ON unit_conversions(item_id);
