package com.omnistock.procurement.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record PurchaseOrderRequest(
    @NotNull(message = "Outlet ID is required")
    UUID outletId,

    @NotNull(message = "Supplier ID is required")
    UUID supplierId,

    UUID sourcePurchaseRequestId,

    String notes,

    @NotEmpty(message = "At least one line item is required")
    @Valid
    List<POLineItemRequest> lineItems
) {
}
