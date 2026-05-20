package com.omnistock.inventory.api;

import com.omnistock.inventory.dto.VarianceItemResponse;
import com.omnistock.inventory.dto.VarianceReportResponse;
import com.omnistock.inventory.service.VarianceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory")
@Tag(name = "Variance Analysis", description = "Variance report and top variance queries")
public class VarianceController {

    private final VarianceService varianceService;

    public VarianceController(VarianceService varianceService) {
        this.varianceService = varianceService;
    }

    @GetMapping("/opname/{sessionId}/variance")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Generate variance report for an opname session")
    public ResponseEntity<VarianceReportResponse> generateVarianceReport(@PathVariable UUID sessionId) {
        return ResponseEntity.ok(varianceService.generateVarianceReport(sessionId));
    }

    @GetMapping("/variance/top")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get top variance items across all opname sessions")
    public ResponseEntity<List<VarianceItemResponse>> getTopVarianceItems(
            @RequestParam UUID outletId,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(varianceService.getTopVarianceItems(outletId, limit));
    }
}
