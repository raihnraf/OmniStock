package com.omnistock.inventory.api;

import com.omnistock.inventory.dto.TransferLineItemResponse;
import com.omnistock.inventory.dto.TransferRequest;
import com.omnistock.inventory.dto.TransferResponse;
import com.omnistock.inventory.service.TransferService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory/transfers")
@Tag(name = "Stock Transfers", description = "Inter-outlet stock transfer endpoints")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER')")
    @Operation(summary = "Create a stock transfer")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Transfer created"),
        @ApiResponse(responseCode = "400", description = "Invalid request")
    })
    public ResponseEntity<TransferResponse> createTransfer(
            @RequestParam UUID sourceOutletId,
            @Valid @RequestBody TransferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(transferService.createTransfer(sourceOutletId, request));
    }

    @PutMapping("/{id}/dispatch")
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER')")
    @Operation(summary = "Dispatch a transfer (decrements source stock)")
    public ResponseEntity<TransferResponse> dispatchTransfer(@PathVariable UUID id) {
        return ResponseEntity.ok(transferService.dispatchTransfer(id));
    }

    @PutMapping("/{id}/receive")
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER')")
    @Operation(summary = "Receive a transfer (increments destination stock)")
    public ResponseEntity<TransferResponse> receiveTransfer(
            @PathVariable UUID id,
            @RequestBody List<UUID> lineItemIds) {
        return ResponseEntity.ok(transferService.receiveTransfer(id, lineItemIds));
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER')")
    @Operation(summary = "Cancel a transfer")
    public ResponseEntity<TransferResponse> cancelTransfer(@PathVariable UUID id) {
        return ResponseEntity.ok(transferService.cancelTransfer(id));
    }

    @GetMapping("/in-transit")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get in-transit transfers for an outlet")
    public ResponseEntity<List<TransferResponse>> getInTransitTransfers(
            @RequestParam UUID outletId) {
        return ResponseEntity.ok(transferService.getInTransitTransfers(outletId));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List transfers for an outlet (paginated)")
    public ResponseEntity<Page<TransferResponse>> listTransfers(
            @RequestParam UUID outletId,
            @RequestParam(defaultValue = "sent") String direction,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(transferService.listTransfers(outletId, direction, page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get transfer detail")
    public ResponseEntity<TransferResponse> getTransfer(@PathVariable UUID id) {
        return ResponseEntity.ok(transferService.getTransfer(id));
    }

    @GetMapping("/{id}/line-items")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get transfer line items")
    public ResponseEntity<List<TransferLineItemResponse>> getTransferLineItems(@PathVariable UUID id) {
        return ResponseEntity.ok(transferService.getTransferLineItems(id));
    }
}
