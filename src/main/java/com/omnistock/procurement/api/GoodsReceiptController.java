package com.omnistock.procurement.api;

import com.omnistock.procurement.dto.GoodsReceiptLineItemResponse;
import com.omnistock.procurement.dto.GoodsReceiptRequest;
import com.omnistock.procurement.dto.GoodsReceiptResponse;
import com.omnistock.procurement.service.GoodsReceiptService;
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
@RequestMapping("/api/goods-receipts")
@Tag(name = "Goods Receipt", description = "Receive goods against purchase orders")
public class GoodsReceiptController {

    private final GoodsReceiptService goodsReceiptService;

    public GoodsReceiptController(GoodsReceiptService goodsReceiptService) {
        this.goodsReceiptService = goodsReceiptService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_STAFF')")
    @Operation(summary = "Receive goods against a purchase order")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Goods receipt created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "PO not found"),
            @ApiResponse(responseCode = "409", description = "Cannot receive against this PO status")
    })
    public ResponseEntity<GoodsReceiptResponse> receiveGoods(
            @Parameter(description = "Goods receipt details") @Valid @RequestBody GoodsReceiptRequest request) {
        // Get receiver from security context (simplified — use a placeholder ID)
        String receiverId = "system";
        GoodsReceiptResponse response = goodsReceiptService.receiveGoods(request, receiverId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_OUTLET_MANAGER', 'ROLE_COST_CONTROL', 'ROLE_FINANCE')")
    @Operation(summary = "Get a goods receipt by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Goods receipt found"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "Goods receipt not found")
    })
    public ResponseEntity<GoodsReceiptResponse> getGoodsReceipt(
            @Parameter(description = "GR ID") @PathVariable UUID id) {
        return ResponseEntity.ok(goodsReceiptService.getGoodsReceipt(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_OUTLET_MANAGER', 'ROLE_COST_CONTROL', 'ROLE_FINANCE')")
    @Operation(summary = "List goods receipts by PO or outlet")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of goods receipts"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<List<GoodsReceiptResponse>> listGoodsReceipts(
            @Parameter(description = "Filter by PO ID") @RequestParam(required = false) UUID poId,
            @Parameter(description = "Filter by outlet ID") @RequestParam(required = false) UUID outletId) {
        List<GoodsReceiptResponse> results;
        if (poId != null) {
            results = goodsReceiptService.getGoodsReceiptsByPO(poId);
        } else if (outletId != null) {
            results = goodsReceiptService.listGoodsReceiptsByOutlet(outletId);
        } else {
            results = List.of();
        }
        return ResponseEntity.ok(results);
    }

    @GetMapping("/{id}/line-items")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_OUTLET_MANAGER', 'ROLE_COST_CONTROL', 'ROLE_FINANCE')")
    @Operation(summary = "Get line items for a goods receipt")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of line items"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "GR not found")
    })
    public ResponseEntity<List<GoodsReceiptLineItemResponse>> getGoodsReceiptLineItems(
            @Parameter(description = "GR ID") @PathVariable UUID id) {
        return ResponseEntity.ok(goodsReceiptService.getGoodsReceiptLineItems(id));
    }
}
