package com.omnistock.procurement.domain;

public enum POStatus {
    DRAFT,
    ISSUED,
    PARTIALLY_RECEIVED,
    FULLY_RECEIVED;

    public boolean canTransitionTo(POStatus next) {
        return switch (this) {
            case DRAFT -> next == ISSUED;
            case ISSUED -> next == PARTIALLY_RECEIVED || next == FULLY_RECEIVED;
            case PARTIALLY_RECEIVED -> next == FULLY_RECEIVED;
            case FULLY_RECEIVED -> false;
        };
    }
}
