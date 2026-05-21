package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record SalesEntryResponse(
    UUID id,
    UUID outletId,
    UUID recipeId,
    String recipeName,
    BigDecimal quantitySold,
    LocalDate saleDate,
    Instant createdAt
) {}
