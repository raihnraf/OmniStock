package com.omnistock.inventory.domain;

public enum TransferStatus {
    PENDING,
    DISPATCHED,
    RECEIVED,
    CANCELLED;

    public boolean canTransitionTo(TransferStatus next) {
        return switch (this) {
            case PENDING -> next == DISPATCHED || next == CANCELLED;
            case DISPATCHED -> next == RECEIVED || next == CANCELLED;
            case RECEIVED, CANCELLED -> false;
        };
    }
}
