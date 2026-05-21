-- Audit Record Table
-- Tracks all important system actions for compliance and debugging

CREATE TABLE audit_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    performed_by UUID NOT NULL REFERENCES users(id),
    outlet_id UUID REFERENCES outlets(id) ON DELETE SET NULL,
    action_type VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id UUID NOT NULL,
    before_values JSONB,
    after_values JSONB,
    timestamp TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    source_document_ref VARCHAR(100)
);

-- Index for querying audits by user
CREATE INDEX idx_audit_records_performed_by ON audit_records(performed_by);

-- Index for querying audits by outlet
CREATE INDEX idx_audit_records_outlet ON audit_records(outlet_id);

-- Index for querying audits by entity
CREATE INDEX idx_audit_records_entity ON audit_records(entity_type, entity_id);

-- Index for time-based queries
CREATE INDEX idx_audit_records_timestamp ON audit_records(timestamp DESC);

-- Index for action type queries
CREATE INDEX idx_audit_records_action_type ON audit_records(action_type);

COMMENT ON TABLE audit_records IS 'Audit log of all important system actions';
COMMENT ON COLUMN audit_records.performed_by IS 'User who performed the action';
COMMENT ON COLUMN audit_records.outlet_id IS 'Outlet where action was performed (optional)';
COMMENT ON COLUMN audit_records.action_type IS 'Type of action performed (CREATE, UPDATE, STOCK_IN, etc.)';
COMMENT ON COLUMN audit_records.entity_type IS 'Type of entity affected (Item, StockMovement, etc.)';
COMMENT ON COLUMN audit_records.entity_id IS 'ID of the affected entity';
COMMENT ON COLUMN audit_records.before_values IS 'JSON representation of entity state before change';
COMMENT ON COLUMN audit_records.after_values IS 'JSON representation of entity state after change';
COMMENT ON COLUMN audit_records.source_document_ref IS 'Reference to source document (PR#, PO#, etc.)';
