package com.omnistock.shared.exception;

import java.util.UUID;

public class OutletNotFoundException extends RuntimeException {
    public OutletNotFoundException(UUID id) {
        super("Outlet not found with id: " + id);
    }
}
