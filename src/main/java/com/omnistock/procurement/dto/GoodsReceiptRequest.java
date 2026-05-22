package com.omnistock.procurement.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record GoodsReceiptRequest(
    @NotNull(message = "Purchase order ID is required")
    UUID purchaseOrderId,

    String notes,

    @NotEmpty(message = "At least one line item is required")
    @Valid
    List<GoodsReceiptLineItemRequest> lineItems
) {
}
