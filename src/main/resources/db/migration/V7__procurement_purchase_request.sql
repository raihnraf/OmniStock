-- V7: Procurement purchase request workflow
-- Creates tables for purchase request and purchase request line items

CREATE TABLE purchase_request (
    id UUID PRIMARY KEY,
    pr_number VARCHAR(50) UNIQUE NOT NULL,
    outlet_id UUID NOT NULL,
    requester_id UUID NOT NULL,
    preferred_supplier_id UUID NOT NULL REFERENCES supplier(id),
    status VARCHAR(20) NOT NULL CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'REJECTED')),
    rejection_reason TEXT,
    notes VARCHAR(500),
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW(),
    submitted_at TIMESTAMP,
    approved_at TIMESTAMP
);

CREATE TABLE purchase_request_line_item (
    id UUID PRIMARY KEY,
    purchase_request_id UUID NOT NULL REFERENCES purchase_request(id),
    item_id UUID NOT NULL,
    requested_quantity NUMERIC(12,2) NOT NULL CHECK (requested_quantity > 0),
    estimated_price NUMERIC(12,2),
    purchase_unit VARCHAR(50) NOT NULL
);

-- Indexes
CREATE INDEX idx_pr_outlet_status ON purchase_request(outlet_id, status);
CREATE INDEX idx_pr_status ON purchase_request(status);
CREATE INDEX idx_pr_outlet_created ON purchase_request(outlet_id, created_at);
CREATE INDEX idx_prli_pr_id ON purchase_request_line_item(purchase_request_id);
