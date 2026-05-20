-- Stock Opname Workflow: opname_sessions, opname_items

CREATE TABLE IF NOT EXISTS opname_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    outlet_id UUID NOT NULL REFERENCES outlets(id) ON DELETE RESTRICT,
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'ADJUSTED', 'CANCELLED')),
    created_by UUID REFERENCES users(id),
    submitted_at TIMESTAMP WITH TIME ZONE,
    approved_by UUID REFERENCES users(id),
    approved_at TIMESTAMP WITH TIME ZONE,
    adjusted_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_opname_sessions_outlet_status ON opname_sessions(outlet_id, status);
CREATE INDEX idx_opname_sessions_outlet_created ON opname_sessions(outlet_id, created_at DESC);

CREATE TABLE IF NOT EXISTS opname_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    opname_session_id UUID NOT NULL REFERENCES opname_sessions(id) ON DELETE CASCADE,
    item_id UUID NOT NULL REFERENCES items(id) ON DELETE RESTRICT,
    system_quantity DECIMAL(12,4) NOT NULL,
    physical_quantity DECIMAL(12,4) NOT NULL,
    variance DECIMAL(12,4),
    unit_cost DECIMAL(12,4),
    variance_value DECIMAL(14,4),
    counted_by UUID REFERENCES users(id),
    counted_at TIMESTAMP WITH TIME ZONE,
    notes VARCHAR(500),
    UNIQUE(opname_session_id, item_id)
);

CREATE INDEX idx_opname_items_session ON opname_items(opname_session_id);
CREATE INDEX idx_opname_items_item ON opname_items(item_id);
