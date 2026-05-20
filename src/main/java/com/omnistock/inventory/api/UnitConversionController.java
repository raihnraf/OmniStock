package com.omnistock.inventory.api;

import com.omnistock.inventory.dto.UnitConversionRequest;
import com.omnistock.inventory.dto.UnitConversionResponse;
import com.omnistock.inventory.service.UnitConversionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory/items/{itemId}/conversions")
@Tag(name = "Unit Conversions", description = "Unit conversion management and calculation")
public class UnitConversionController {

    private final UnitConversionService unitConversionService;

    public UnitConversionController(UnitConversionService unitConversionService) {
        this.unitConversionService = unitConversionService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER', 'CHEF')")
    @Operation(summary = "Create a unit conversion")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Conversion created"),
        @ApiResponse(responseCode = "400", description = "Invalid request")
    })
    public ResponseEntity<Void> createConversion(
            @PathVariable UUID itemId,
            @Valid @RequestBody UnitConversionRequest request) {
        unitConversionService.createConversion(itemId, request.fromUnit(), request.toUnit(), request.factor());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List conversions for an item")
    public ResponseEntity<List<UnitConversionResponse>> getConversions(@PathVariable UUID itemId) {
        return ResponseEntity.ok(unitConversionService.getConversionsForItem(itemId));
    }

    @GetMapping("/convert")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Perform a unit conversion")
    public ResponseEntity<Map<String, Object>> convert(
            @PathVariable UUID itemId,
            @RequestParam String from,
            @RequestParam String to,
            @RequestParam BigDecimal qty) {
        BigDecimal result = unitConversionService.convert(itemId, from, to, qty);
        return ResponseEntity.ok(Map.of(
                "fromUnit", from,
                "toUnit", to,
                "fromQuantity", qty,
                "toQuantity", result
        ));
    }
}
