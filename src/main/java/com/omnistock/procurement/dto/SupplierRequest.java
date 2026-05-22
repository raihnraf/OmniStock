package com.omnistock.procurement.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SupplierRequest(
    @NotBlank(message = "Supplier code is required")
    @Size(max = 50, message = "Code must be at most 50 characters")
    String code,

    @NotBlank(message = "Supplier name is required")
    @Size(max = 100, message = "Name must be at most 100 characters")
    String name,

    @Size(max = 100, message = "Contact person must be at most 100 characters")
    String contactPerson,

    @Email(message = "Email must be valid")
    @Size(max = 100, message = "Email must be at most 100 characters")
    String email,

    @Size(max = 50, message = "Phone must be at most 50 characters")
    String phone,

    String address,

    @Positive(message = "Lead time days must be positive")
    Integer leadTimeDays,

    @Size(max = 50, message = "Payment terms must be at most 50 characters")
    String paymentTerms
) {
}
