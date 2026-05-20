package com.omnistock.inventory.domain;

public enum MovementType {
    STOCK_IN,
    STOCK_OUT,
    TRANSFER,
    ADJUSTMENT,
    OPNAME,
    WASTE;

    public boolean isInflow() {
        return this == STOCK_IN || this == TRANSFER;
    }

    public boolean isOutflow() {
        return this == STOCK_OUT || this == WASTE || this == ADJUSTMENT;
    }
}
