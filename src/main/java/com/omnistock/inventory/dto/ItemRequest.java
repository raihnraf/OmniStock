package com.omnistock.inventory.dto;

import com.omnistock.inventory.domain.ItemCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ItemRequest(
    @NotNull(message = "Category is required")
    ItemCategory category,

    @NotBlank(message = "Name is required")
    @Size(max = 200, message = "Name must not exceed 200 characters")
    String name,

    @NotBlank(message = "Code is required")
    @Size(max = 50, message = "Code must not exceed 50 characters")
    String code,

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    String description,

    @NotBlank(message = "Base unit is required")
    @Size(max = 30, message = "Base unit must not exceed 30 characters")
    String baseUnit
) {
}
