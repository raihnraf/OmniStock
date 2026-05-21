package com.omnistock.costcontrol.api;

import com.omnistock.costcontrol.dto.*;
import com.omnistock.costcontrol.service.DashboardService;
import com.omnistock.costcontrol.service.OutletCostComparisonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/costcontrol/dashboard")
@Tag(name = "Cost Control - Dashboard (RPT-03)", description = "Dashboard API with daily food cost, top waste, purchase trends, outlet comparison")
public class DashboardController {

    private final DashboardService dashboardService;
    private final OutletCostComparisonService outletComparisonService;

    public DashboardController(DashboardService dashboardService,
                               OutletCostComparisonService outletComparisonService) {
        this.dashboardService = dashboardService;
        this.outletComparisonService = outletComparisonService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'COST_CONTROL', 'FINANCE')")
    @Operation(summary = "Get full cost control dashboard (daily food cost, top waste, purchase trends, outlet comparison)")
    public ResponseEntity<DashboardResponse> getDashboard(
            @RequestParam UUID outletId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "10") int topWasteLimit) {
        return ResponseEntity.ok(dashboardService.getDashboard(outletId, startDate, endDate, topWasteLimit));
    }

    @GetMapping("/daily-food-cost")
    @PreAuthorize("hasAnyRole('ADMIN', 'COST_CONTROL', 'FINANCE')")
    @Operation(summary = "Get daily food cost trend")
    public ResponseEntity<DailyFoodCostResponse> getDailyFoodCost(
            @RequestParam UUID outletId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(dashboardService.getDailyFoodCost(outletId, startDate, endDate));
    }

    @GetMapping("/top-wasted-items")
    @PreAuthorize("hasAnyRole('ADMIN', 'COST_CONTROL', 'FINANCE')")
    @Operation(summary = "Get top wasted items by variance value")
    public ResponseEntity<TopWastedItemsResponse> getTopWastedItems(
            @RequestParam UUID outletId,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(dashboardService.getTopWastedItems(outletId, limit));
    }

    @GetMapping("/purchase-trend")
    @PreAuthorize("hasAnyRole('ADMIN', 'COST_CONTROL', 'FINANCE')")
    @Operation(summary = "Get purchase trend over time")
    public ResponseEntity<PurchaseTrendResponse> getPurchaseTrend(
            @RequestParam UUID outletId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(dashboardService.getPurchaseTrend(outletId, startDate, endDate));
    }

    @GetMapping("/outlet-comparison")
    @PreAuthorize("hasAnyRole('ADMIN', 'COST_CONTROL', 'FINANCE')")
    @Operation(summary = "Get outlet cost comparison ranked by food cost % (RPT-04)")
    public ResponseEntity<OutletCostComparisonResponse> getOutletComparison(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(outletComparisonService.compareOutlets(startDate, endDate));
    }
}
