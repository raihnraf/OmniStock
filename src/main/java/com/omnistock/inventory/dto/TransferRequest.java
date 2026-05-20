package com.omnistock.inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record TransferRequest(
    UUID destinationOutletId,

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    String notes,

    @NotEmpty(message = "At least one line item is required")
    @Valid
    List<TransferLineItemRequest> lineItems
) {
}
