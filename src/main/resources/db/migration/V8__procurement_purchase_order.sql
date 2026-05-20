-- V8: Procurement purchase order management
-- Creates tables for purchase order and PO line items

CREATE TABLE purchase_order (
    id UUID PRIMARY KEY,
    po_number VARCHAR(50) UNIQUE NOT NULL,
    outlet_id UUID NOT NULL,
    supplier_id UUID NOT NULL REFERENCES supplier(id),
    source_purchase_request_id UUID REFERENCES purchase_request(id),
    status VARCHAR(30) NOT NULL CHECK (status IN ('DRAFT', 'ISSUED', 'PARTIALLY_RECEIVED', 'FULLY_RECEIVED')),
    notes VARCHAR(500),
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW(),
    issued_at TIMESTAMP
);

CREATE TABLE po_line_item (
    id UUID PRIMARY KEY,
    purchase_order_id UUID NOT NULL REFERENCES purchase_order(id),
    item_id UUID NOT NULL,
    ordered_quantity NUMERIC(12,2) NOT NULL CHECK (ordered_quantity > 0),
    received_quantity NUMERIC(12,2) DEFAULT 0 CHECK (received_quantity >= 0),
    agreed_unit_price NUMERIC(12,2) NOT NULL,
    purchase_unit VARCHAR(50) NOT NULL
);

-- Indexes
CREATE INDEX idx_po_supplier_status ON purchase_order(supplier_id, status);
CREATE INDEX idx_po_outlet_created ON purchase_order(outlet_id, created_at);
CREATE INDEX idx_po_source_pr ON purchase_order(source_purchase_request_id);
CREATE INDEX idx_poli_po_id ON po_line_item(purchase_order_id);
