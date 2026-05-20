package com.omnistock.shared.dto;

import com.omnistock.shared.domain.OutletType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OutletRequest(
    @NotBlank @Size(max = 100) String name,
    @NotNull OutletType type,
    @NotBlank @Size(max = 20) String code,
    @Size(max = 500) String address
) {
}
