package com.omnistock.costcontrol.api;

import com.omnistock.costcontrol.dto.SalesEntryRequest;
import com.omnistock.costcontrol.dto.SalesEntryResponse;
import com.omnistock.costcontrol.service.SalesEntryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/costcontrol/sales")
@Tag(name = "Cost Control - Sales Entry", description = "Manual sales entry for demo POS boundary (THAC-04)")
public class SalesEntryController {

    private final SalesEntryService salesEntryService;

    public SalesEntryController(SalesEntryService salesEntryService) {
        this.salesEntryService = salesEntryService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CHEF', 'OUTLET_MANAGER')")
    @Operation(summary = "Create manual sales entry (THAC-04)")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Sales entry created"),
        @ApiResponse(responseCode = "400", description = "Invalid request"),
        @ApiResponse(responseCode = "403", description = "Insufficient role")
    })
    public ResponseEntity<SalesEntryResponse> createSalesEntry(
            @RequestParam UUID outletId,
            @Valid @RequestBody SalesEntryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(salesEntryService.createEntry(outletId, request));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List sales entries by date range (paginated)")
    public ResponseEntity<Page<SalesEntryResponse>> listSalesEntries(
            @RequestParam UUID outletId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Pageable pageable) {
        return ResponseEntity.ok(salesEntryService.getEntriesByOutletAndDateRange(outletId, startDate, endDate, pageable));
    }
}
