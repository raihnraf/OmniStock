package com.omnistock.inventory.domain;

public enum OpnameStatus {
    DRAFT,
    SUBMITTED,
    APPROVED,
    ADJUSTED,
    CANCELLED;

    public boolean canTransitionTo(OpnameStatus next) {
        return switch (this) {
            case DRAFT -> next == SUBMITTED || next == CANCELLED;
            case SUBMITTED -> next == APPROVED || next == CANCELLED;
            case APPROVED -> next == ADJUSTED;
            case ADJUSTED, CANCELLED -> false;
        };
    }
}
