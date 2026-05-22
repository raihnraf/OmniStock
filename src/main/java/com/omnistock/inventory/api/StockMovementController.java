package com.omnistock.inventory.api;

import com.omnistock.inventory.dto.StockBalanceResponse;
import com.omnistock.inventory.dto.StockMovementRequest;
import com.omnistock.inventory.dto.StockMovementResponse;
import com.omnistock.inventory.service.StockMovementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory")
@Tag(name = "Stock Movements", description = "Stock movement recording and balance queries")
public class StockMovementController {

    private final StockMovementService stockMovementService;

    public StockMovementController(StockMovementService stockMovementService) {
        this.stockMovementService = stockMovementService;
    }

    @PostMapping("/items/{itemId}/movements")
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER', 'CHEF', 'STAFF')")
    @Operation(summary = "Record a stock movement")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Movement recorded"),
        @ApiResponse(responseCode = "400", description = "Invalid request")
    })
    public ResponseEntity<StockMovementResponse> recordMovement(
            @PathVariable UUID itemId,
            @Valid @RequestBody StockMovementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(stockMovementService.recordMovement(itemId, request));
    }

    @GetMapping("/items/{itemId}/balance")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get current stock balance for an item")
    public ResponseEntity<StockBalanceResponse> getBalance(@PathVariable UUID itemId) {
        return ResponseEntity.ok(stockMovementService.getBalance(itemId));
    }

    @GetMapping("/items/{itemId}/movements")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get movement history for an item (paginated)")
    public ResponseEntity<Page<StockMovementResponse>> getMovementHistory(
            @PathVariable UUID itemId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(stockMovementService.getMovementHistory(itemId, page, size));
    }

    @GetMapping("/balances")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get all balances for an outlet")
    public ResponseEntity<List<StockBalanceResponse>> getAllBalances(
            @RequestParam UUID outletId) {
        return ResponseEntity.ok(stockMovementService.getAllBalances(outletId));
    }
}
