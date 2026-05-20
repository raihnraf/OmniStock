package com.omnistock.inventory.api;

import com.omnistock.inventory.domain.ItemParLevel;
import com.omnistock.inventory.dto.ItemParLevelRequest;
import com.omnistock.inventory.dto.LowStockAlertResponse;
import com.omnistock.inventory.service.LowStockService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory")
@Tag(name = "Low Stock Alerts", description = "Low stock alerts and par level management")
public class LowStockController {

    private final LowStockService lowStockService;

    public LowStockController(LowStockService lowStockService) {
        this.lowStockService = lowStockService;
    }

    @GetMapping("/low-stock")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get low stock alerts for an outlet")
    public ResponseEntity<List<LowStockAlertResponse>> getLowStockItems(
            @RequestParam UUID outletId) {
        return ResponseEntity.ok(lowStockService.getLowStockItems(outletId));
    }

    @PostMapping("/par-levels")
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER')")
    @Operation(summary = "Set par level for an item at an outlet")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Par level set"),
        @ApiResponse(responseCode = "400", description = "Invalid request")
    })
    public ResponseEntity<Void> setParLevel(
            @RequestParam UUID outletId,
            @Valid @RequestBody ItemParLevelRequest request) {
        lowStockService.setParLevel(request.itemId(), outletId, request.minLevel(), request.maxLevel());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/par-levels")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List par levels for an outlet")
    public ResponseEntity<List<ItemParLevel>> getParLevelsForOutlet(
            @RequestParam UUID outletId) {
        return ResponseEntity.ok(lowStockService.getParLevelsForOutlet(outletId));
    }

    @PutMapping("/low-stock/{id}/acknowledge")
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER')")
    @Operation(summary = "Acknowledge a low stock alert")
    public ResponseEntity<Void> acknowledgeAlert(@PathVariable UUID id) {
        lowStockService.acknowledgeAlert(id);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/low-stock/{id}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER')")
    @Operation(summary = "Resolve a low stock alert")
    public ResponseEntity<Void> resolveAlert(@PathVariable UUID id) {
        lowStockService.resolveAlert(id);
        return ResponseEntity.ok().build();
    }
}
