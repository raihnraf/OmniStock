-- V9: Procurement goods receipt
-- Creates tables for goods receipt and goods receipt line items

CREATE TABLE goods_receipt (
    id UUID PRIMARY KEY,
    gr_number VARCHAR(50) UNIQUE NOT NULL,
    purchase_order_id UUID NOT NULL REFERENCES purchase_order(id),
    outlet_id UUID NOT NULL,
    receiver_id UUID NOT NULL,
    received_at TIMESTAMP NOT NULL,
    notes VARCHAR(500),
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE goods_receipt_line_item (
    id UUID PRIMARY KEY,
    goods_receipt_id UUID NOT NULL REFERENCES goods_receipt(id),
    po_line_item_id UUID NOT NULL,
    item_id UUID NOT NULL,
    actual_quantity NUMERIC(12,2) NOT NULL CHECK (actual_quantity > 0),
    actual_unit_cost NUMERIC(12,2) NOT NULL
);

-- Indexes
CREATE INDEX idx_gr_po_id ON goods_receipt(purchase_order_id);
CREATE INDEX idx_gr_outlet_created ON goods_receipt(outlet_id, created_at);
CREATE INDEX idx_grli_gr_id ON goods_receipt_line_item(goods_receipt_id);
