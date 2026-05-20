package com.omnistock.procurement.dto;

import java.time.Instant;
import java.util.UUID;

public record SupplierResponse(
    UUID id,
    String code,
    String name,
    String contactPerson,
    String email,
    String phone,
    String address,
    Integer leadTimeDays,
    String paymentTerms,
    boolean active,
    Instant createdAt,
    Instant updatedAt
) {
}
