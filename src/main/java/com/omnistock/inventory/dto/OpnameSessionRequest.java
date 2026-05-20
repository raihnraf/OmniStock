package com.omnistock.inventory.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record OpnameSessionRequest(
    @NotNull(message = "Period start is required")
    LocalDate periodStart,

    @NotNull(message = "Period end is required")
    LocalDate periodEnd
) {
}
