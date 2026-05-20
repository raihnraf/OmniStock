package com.omnistock.procurement.domain;

public enum PRStatus {
    DRAFT,
    SUBMITTED,
    APPROVED,
    REJECTED;

    public boolean canTransitionTo(PRStatus next) {
        return switch (this) {
            case DRAFT -> next == SUBMITTED;
            case SUBMITTED -> next == APPROVED || next == REJECTED;
            case APPROVED, REJECTED -> false;
        };
    }
}
