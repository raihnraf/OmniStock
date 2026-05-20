package com.omnistock.procurement.api;

import com.omnistock.procurement.domain.PRStatus;
import com.omnistock.procurement.dto.PurchaseRequestLineItemResponse;
import com.omnistock.procurement.dto.PurchaseRequestRequest;
import com.omnistock.procurement.dto.PurchaseRequestResponse;
import com.omnistock.procurement.service.PurchaseRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/purchase-requests")
@Tag(name = "Purchase Requests", description = "PR creation and approval workflow")
public class PurchaseRequestController {

    private final PurchaseRequestService purchaseRequestService;

    public PurchaseRequestController(PurchaseRequestService purchaseRequestService) {
        this.purchaseRequestService = purchaseRequestService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_OUTLET_MANAGER', 'ROLE_CHEF')")
    @Operation(summary = "Create a new purchase request")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "PR created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<PurchaseRequestResponse> createPurchaseRequest(
            @Parameter(description = "PR details") @Valid @RequestBody PurchaseRequestRequest request) {
        PurchaseRequestResponse response = purchaseRequestService.createPurchaseRequest(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_OUTLET_MANAGER', 'ROLE_CHEF')")
    @Operation(summary = "Submit a draft purchase request for approval")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "PR submitted"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "PR not found"),
            @ApiResponse(responseCode = "409", description = "Invalid status transition")
    })
    public ResponseEntity<PurchaseRequestResponse> submitPurchaseRequest(
            @Parameter(description = "PR ID") @PathVariable UUID id) {
        return ResponseEntity.ok(purchaseRequestService.submitPurchaseRequest(id));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER')")
    @Operation(summary = "Approve a submitted purchase request")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "PR approved"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "PR not found"),
            @ApiResponse(responseCode = "409", description = "Invalid status transition")
    })
    public ResponseEntity<PurchaseRequestResponse> approvePurchaseRequest(
            @Parameter(description = "PR ID") @PathVariable UUID id) {
        return ResponseEntity.ok(purchaseRequestService.approvePurchaseRequest(id));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER')")
    @Operation(summary = "Reject a submitted purchase request with reason")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "PR rejected"),
            @ApiResponse(responseCode = "400", description = "Missing rejection reason"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "PR not found"),
            @ApiResponse(responseCode = "409", description = "Invalid status transition")
    })
    public ResponseEntity<PurchaseRequestResponse> rejectPurchaseRequest(
            @Parameter(description = "PR ID") @PathVariable UUID id,
            @Parameter(description = "Rejection reason") @RequestBody Map<String, String> body) {
        String reason = body.get("reason");
        return ResponseEntity.ok(purchaseRequestService.rejectPurchaseRequest(id, reason));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_OUTLET_MANAGER', 'ROLE_CHEF', 'ROLE_COST_CONTROL', 'ROLE_FINANCE')")
    @Operation(summary = "Get a purchase request by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "PR found"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "PR not found")
    })
    public ResponseEntity<PurchaseRequestResponse> getPurchaseRequest(
            @Parameter(description = "PR ID") @PathVariable UUID id) {
        return ResponseEntity.ok(purchaseRequestService.getPurchaseRequest(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_OUTLET_MANAGER', 'ROLE_CHEF', 'ROLE_COST_CONTROL', 'ROLE_FINANCE')")
    @Operation(summary = "List purchase requests by outlet or status")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of PRs"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<List<PurchaseRequestResponse>> listPurchaseRequests(
            @Parameter(description = "Filter by outlet ID") @RequestParam(required = false) UUID outletId,
            @Parameter(description = "Filter by status") @RequestParam(required = false) PRStatus status) {
        List<PurchaseRequestResponse> results;
        if (outletId != null) {
            results = purchaseRequestService.listPurchaseRequestsByOutlet(outletId);
        } else if (status != null) {
            results = purchaseRequestService.listPurchaseRequestsByStatus(status);
        } else {
            results = List.of();
        }
        return ResponseEntity.ok(results);
    }

    @GetMapping("/{id}/line-items")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_OUTLET_MANAGER', 'ROLE_CHEF', 'ROLE_COST_CONTROL', 'ROLE_FINANCE')")
    @Operation(summary = "Get line items for a purchase request")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of line items"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "PR not found")
    })
    public ResponseEntity<List<PurchaseRequestLineItemResponse>> getPurchaseRequestLineItems(
            @Parameter(description = "PR ID") @PathVariable UUID id) {
        return ResponseEntity.ok(purchaseRequestService.getPurchaseRequestLineItems(id));
    }
}
