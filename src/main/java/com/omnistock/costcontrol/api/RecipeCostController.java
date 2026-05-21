package com.omnistock.costcontrol.api;

import com.omnistock.costcontrol.dto.RecipeCostResponse;
import com.omnistock.costcontrol.service.RecipeCostCacheService;
import com.omnistock.costcontrol.service.RecipeCostingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/costcontrol/recipes")
@Tag(name = "Cost Control - Recipe Costing", description = "Recipe costing engine endpoints (RCPE-03 to RCPE-07)")
public class RecipeCostController {

    private final RecipeCostCacheService cacheService;
    private final RecipeCostingService recipeCostingService;

    public RecipeCostController(RecipeCostCacheService cacheService,
                                RecipeCostingService recipeCostingService) {
        this.cacheService = cacheService;
        this.recipeCostingService = recipeCostingService;
    }

    @GetMapping("/{id}/cost")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get recipe cost breakdown with line-level costs (RCPE-03, RCPE-04, RCPE-05, RCPE-06)")
    public ResponseEntity<RecipeCostResponse> getRecipeCost(
            @PathVariable UUID id,
            @RequestParam UUID outletId) {
        RecipeCostResponse cost = cacheService.getOrComputeCost(id, outletId);
        return ResponseEntity.ok(cost);
    }

    @PostMapping("/{id}/cost/recalculate")
    @PreAuthorize("hasAnyRole('ADMIN', 'CHEF')")
    @Operation(summary = "Force recalculate recipe cost (invalidate cache) (RCPE-07)")
    public ResponseEntity<RecipeCostResponse> recalculateCost(
            @PathVariable UUID id,
            @RequestParam UUID outletId) {
        cacheService.invalidateCost(id, outletId);
        RecipeCostResponse cost = cacheService.getOrComputeCost(id, outletId);
        return ResponseEntity.ok(cost);
    }

    @PostMapping("/recommended-price")
    @PreAuthorize("hasAnyRole('ADMIN', 'CHEF')")
    @Operation(summary = "Calculate recommended selling price for a target food cost %")
    public ResponseEntity<BigDecimal> calculateRecommendedPrice(
            @RequestParam BigDecimal totalCost,
            @RequestParam(defaultValue = "30") BigDecimal targetFoodCostPct) {
        BigDecimal recommended = recipeCostingService.calculateRecommendedSellingPrice(totalCost, targetFoodCostPct);
        return ResponseEntity.ok(recommended);
    }
}
