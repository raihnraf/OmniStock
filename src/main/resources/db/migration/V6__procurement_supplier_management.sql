-- V6: Procurement supplier management
-- Creates tables for supplier, item-supplier mapping, and price history tracking

CREATE TABLE supplier (
    id UUID PRIMARY KEY,
    code VARCHAR(50) UNIQUE NOT NULL,
    name VARCHAR(100) NOT NULL,
    contact_person VARCHAR(100),
    email VARCHAR(100),
    phone VARCHAR(50),
    address TEXT,
    lead_time_days INT,
    payment_terms VARCHAR(50),
    active BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE item_supplier (
    id UUID PRIMARY KEY,
    item_id UUID NOT NULL,
    supplier_id UUID NOT NULL REFERENCES supplier(id),
    price NUMERIC(12,2) NOT NULL,
    purchase_unit VARCHAR(50) NOT NULL,
    active BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW(),
    UNIQUE(item_id, supplier_id)
);

CREATE TABLE supplier_price_history (
    id UUID PRIMARY KEY,
    item_id UUID NOT NULL,
    supplier_id UUID NOT NULL REFERENCES supplier(id),
    previous_price NUMERIC(12,2),
    new_price NUMERIC(12,2) NOT NULL,
    effective_date TIMESTAMP NOT NULL,
    changed_by VARCHAR(100),
    created_at TIMESTAMP DEFAULT NOW()
);

-- Indexes
CREATE INDEX idx_item_supplier_item_id ON item_supplier(item_id);
CREATE INDEX idx_item_supplier_supplier_id ON item_supplier(supplier_id);
CREATE INDEX idx_price_history_item_supplier ON supplier_price_history(item_id, supplier_id);
