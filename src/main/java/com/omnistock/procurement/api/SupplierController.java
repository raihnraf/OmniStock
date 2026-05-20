package com.omnistock.procurement.api;

import com.omnistock.procurement.dto.ItemSupplierRequest;
import com.omnistock.procurement.dto.ItemSupplierResponse;
import com.omnistock.procurement.dto.PriceHistoryResponse;
import com.omnistock.procurement.dto.SupplierRequest;
import com.omnistock.procurement.dto.SupplierResponse;
import com.omnistock.procurement.service.SupplierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/suppliers")
@Tag(name = "Supplier Management", description = "Supplier CRUD and item-supplier mapping")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER')")
    @Operation(summary = "Create a new supplier")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Supplier created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "409", description = "Supplier code already exists")
    })
    public ResponseEntity<SupplierResponse> createSupplier(
            @Parameter(description = "Supplier details") @Valid @RequestBody SupplierRequest request) {
        SupplierResponse response = supplierService.createSupplier(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER')")
    @Operation(summary = "Update an existing supplier")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Supplier updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "Supplier not found")
    })
    public ResponseEntity<SupplierResponse> updateSupplier(
            @Parameter(description = "Supplier ID") @PathVariable UUID id,
            @Parameter(description = "Updated supplier details") @Valid @RequestBody SupplierRequest request) {
        return ResponseEntity.ok(supplierService.updateSupplier(id, request));
    }

    @DeleteMapping("/{id}/deactivate")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER')")
    @Operation(summary = "Deactivate a supplier")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Supplier deactivated"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "Supplier not found")
    })
    public ResponseEntity<Void> deactivateSupplier(
            @Parameter(description = "Supplier ID") @PathVariable UUID id) {
        supplierService.deactivateSupplier(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_COST_CONTROL', 'ROLE_FINANCE')")
    @Operation(summary = "List all active suppliers")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of active suppliers"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<List<SupplierResponse>> listActiveSuppliers() {
        return ResponseEntity.ok(supplierService.listActiveSuppliers());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_COST_CONTROL', 'ROLE_FINANCE')")
    @Operation(summary = "Get a supplier by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Supplier found"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "Supplier not found")
    })
    public ResponseEntity<SupplierResponse> getSupplier(
            @Parameter(description = "Supplier ID") @PathVariable UUID id) {
        return ResponseEntity.ok(supplierService.getSupplier(id));
    }

    @PostMapping("/{supplierId}/items")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER')")
    @Operation(summary = "Map an item to a supplier with price")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Item-supplier mapping created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "Supplier not found"),
            @ApiResponse(responseCode = "409", description = "Mapping already exists")
    })
    public ResponseEntity<ItemSupplierResponse> mapItemToSupplier(
            @Parameter(description = "Supplier ID") @PathVariable UUID supplierId,
            @Parameter(description = "Item-supplier mapping details") @Valid @RequestBody ItemSupplierRequest request) {
        // Ensure the supplierId in the path matches the request body
        ItemSupplierRequest validatedRequest = new ItemSupplierRequest(
                request.itemId(), supplierId, request.price(), request.purchaseUnit()
        );
        ItemSupplierResponse response = supplierService.mapItemToSupplier(validatedRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/items/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER')")
    @Operation(summary = "Remove an item-supplier mapping")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Mapping removed"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "404", description = "Mapping not found")
    })
    public ResponseEntity<Void> removeItemSupplierMapping(
            @Parameter(description = "Mapping ID") @PathVariable UUID id) {
        supplierService.removeItemSupplierMapping(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/items")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_COST_CONTROL', 'ROLE_FINANCE')")
    @Operation(summary = "Get suppliers for a specific item")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of item suppliers"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<List<ItemSupplierResponse>> getItemSuppliers(
            @Parameter(description = "Item ID") @RequestParam UUID itemId) {
        return ResponseEntity.ok(supplierService.getItemSuppliers(itemId));
    }

    @GetMapping("/{supplierId}/items")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_COST_CONTROL', 'ROLE_FINANCE')")
    @Operation(summary = "Get items supplied by a specific supplier")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of supplier items"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<List<ItemSupplierResponse>> getSupplierItems(
            @Parameter(description = "Supplier ID") @PathVariable UUID supplierId) {
        return ResponseEntity.ok(supplierService.getSupplierItems(supplierId));
    }

    @GetMapping("/items/{itemId}/price-history")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER', 'ROLE_COST_CONTROL', 'ROLE_FINANCE')")
    @Operation(summary = "Get price history for an item-supplier pair")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Price history"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<List<PriceHistoryResponse>> getPriceHistory(
            @Parameter(description = "Item ID") @PathVariable UUID itemId,
            @Parameter(description = "Supplier ID") @RequestParam UUID supplierId) {
        return ResponseEntity.ok(supplierService.getPriceHistory(itemId, supplierId));
    }
}
