package com.omnistock.costcontrol.api;

import com.omnistock.costcontrol.dto.CogsReportResponse;
import com.omnistock.costcontrol.dto.TheoreticalVsActualResponse;
import com.omnistock.costcontrol.service.CostAnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/costcontrol/analysis")
@Tag(name = "Cost Control - Analysis", description = "Theoretical vs actual, COGS, and inventory valuation (THAC-01 to THAC-03, RPT-01)")
public class CostAnalysisController {

    private final CostAnalysisService costAnalysisService;

    public CostAnalysisController(CostAnalysisService costAnalysisService) {
        this.costAnalysisService = costAnalysisService;
    }

    @GetMapping("/theoretical-vs-actual")
    @PreAuthorize("hasAnyRole('ADMIN', 'COST_CONTROL', 'FINANCE')")
    @Operation(summary = "Get theoretical vs actual food cost variance (THAC-01, THAC-02, THAC-03)")
    public ResponseEntity<TheoreticalVsActualResponse> getTheoreticalVsActual(
            @RequestParam UUID outletId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(costAnalysisService.calculateTheoreticalVsActual(outletId, startDate, endDate));
    }

    @GetMapping("/cogs")
    @PreAuthorize("hasAnyRole('ADMIN', 'COST_CONTROL', 'FINANCE')")
    @Operation(summary = "Get COGS report (RPT-01)")
    public ResponseEntity<CogsReportResponse> getCogsReport(
            @RequestParam UUID outletId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(costAnalysisService.calculateCOGS(outletId, startDate, endDate));
    }

    @GetMapping("/inventory-valuation")
    @PreAuthorize("hasAnyRole('ADMIN', 'COST_CONTROL', 'FINANCE')")
    @Operation(summary = "Get inventory valuation (RPT-02)")
    public ResponseEntity<BigDecimal> getInventoryValuation(
            @RequestParam UUID outletId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOfDate) {
        return ResponseEntity.ok(costAnalysisService.calculateInventoryValuation(outletId, asOfDate));
    }
}
