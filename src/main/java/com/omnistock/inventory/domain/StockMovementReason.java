package com.omnistock.inventory.domain;

import java.util.Set;

public enum StockMovementReason {
    SPOILED,
    EXPIRED,
    OVERCOOKED,
    DROPPED,
    CONTAMINATION,
    COUNT_CORRECTION,
    DATA_ENTRY_ERROR,
    SYSTEM_CORRECTION,
    USAGE,
    SALE,
    STAFF_MEAL,
    OTHER;

    public static final Set<StockMovementReason> WASTE_REASONS = Set.of(
            SPOILED, EXPIRED, OVERCOOKED, DROPPED, CONTAMINATION, OTHER);

    public static final Set<StockMovementReason> ADJUSTMENT_REASONS = Set.of(
            COUNT_CORRECTION, DATA_ENTRY_ERROR, SYSTEM_CORRECTION, OTHER);

    public static final Set<StockMovementReason> STOCK_OUT_REASONS = Set.of(
            USAGE, SALE, STAFF_MEAL, OTHER);
}
