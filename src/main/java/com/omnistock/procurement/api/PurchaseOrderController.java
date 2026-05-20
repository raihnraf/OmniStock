package com.omnistock.procurement.api;

import com.omnistock.procurement.dto.POLineItemResponse;
import com.omnistock.procurement.dto.PurchaseOrderRequest;
import com.omnistock.procurement.dto.PurchaseOrderResponse;
import com.omnistock.procurement.service.PurchaseOrderService;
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
import java.util.UUID;

@RestController
@RequestMapping("/api/purchase-orders")
@Tag(name = "Purchase Orders", description = "PO creation, issuance, and tracking")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    public PurchaseOrderController(PurchaseOrderService purchaseOrderService) {
        this.purchaseOrderService = purchaseOrderService;
    }

    @PostMapping("/from-pr/{prId}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER')")
    @Operation(summary = "Create PO from an approved purchase request")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "PO created"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "PR not found"),
            @ApiResponse(responseCode = "409", description = "PO already exists for PR")
    })
    public ResponseEntity<PurchaseOrderResponse> createPOFromPR(
            @Parameter(description = "PR ID") @PathVariable UUID prId) {
        PurchaseOrderResponse response = purchaseOrderService.createPOFromPR(prId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER')")
    @Operation(summary = "Create a direct PO without PR")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "PO created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<PurchaseOrderResponse> createPODirect(
            @Parameter(description = "PO details") @Valid @RequestBody PurchaseOrderRequest request) {
        PurchaseOrderResponse response = purchaseOrderService.createPODirect(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/issue")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER')")
    @Operation(summary = "Issue a draft PO to supplier")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "PO issued"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "PO not found"),
            @ApiResponse(responseCode = "409", description = "Invalid status transition")
    })
    public ResponseEntity<PurchaseOrderResponse> issuePO(
            @Parameter(description = "PO ID") @PathVariable UUID id) {
        return ResponseEntity.ok(purchaseOrderService.issuePO(id));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_OUTLET_MANAGER', 'ROLE_COST_CONTROL', 'ROLE_FINANCE')")
    @Operation(summary = "Get a purchase order by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "PO found"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "PO not found")
    })
    public ResponseEntity<PurchaseOrderResponse> getPurchaseOrder(
            @Parameter(description = "PO ID") @PathVariable UUID id) {
        return ResponseEntity.ok(purchaseOrderService.getPurchaseOrder(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_OUTLET_MANAGER', 'ROLE_COST_CONTROL', 'ROLE_FINANCE')")
    @Operation(summary = "List purchase orders by outlet or supplier")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of POs"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<List<PurchaseOrderResponse>> listPurchaseOrders(
            @Parameter(description = "Filter by outlet ID") @RequestParam(required = false) UUID outletId,
            @Parameter(description = "Filter by supplier ID") @RequestParam(required = false) UUID supplierId) {
        List<PurchaseOrderResponse> results;
        if (outletId != null) {
            results = purchaseOrderService.listPurchaseOrdersByOutlet(outletId);
        } else if (supplierId != null) {
            results = purchaseOrderService.listPurchaseOrdersBySupplier(supplierId);
        } else {
            results = List.of();
        }
        return ResponseEntity.ok(results);
    }

    @GetMapping("/{id}/line-items")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_OUTLET_MANAGER', 'ROLE_COST_CONTROL', 'ROLE_FINANCE')")
    @Operation(summary = "Get line items for a purchase order")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of line items"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "PO not found")
    })
    public ResponseEntity<List<POLineItemResponse>> getPOLineItems(
            @Parameter(description = "PO ID") @PathVariable UUID id) {
        return ResponseEntity.ok(purchaseOrderService.getPOLineItems(id));
    }
}
