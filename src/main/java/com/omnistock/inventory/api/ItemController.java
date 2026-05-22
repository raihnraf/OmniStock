package com.omnistock.inventory.api;

import com.omnistock.inventory.dto.ItemRequest;
import com.omnistock.inventory.dto.ItemResponse;
import com.omnistock.inventory.service.ItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
@RequestMapping("/api/inventory/items")
@Tag(name = "Inventory Items", description = "Item master CRUD endpoints")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER', 'CHEF')")
    @Operation(summary = "Create a new item")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Item created"),
        @ApiResponse(responseCode = "400", description = "Invalid request"),
        @ApiResponse(responseCode = "403", description = "Insufficient role")
    })
    public ResponseEntity<ItemResponse> createItem(
            @RequestParam UUID outletId,
            @Valid @RequestBody ItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(itemService.createItem(outletId, request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER', 'CHEF')")
    @Operation(summary = "Update an item")
    public ResponseEntity<ItemResponse> updateItem(
            @PathVariable UUID id,
            @Valid @RequestBody ItemRequest request) {
        return ResponseEntity.ok(itemService.updateItem(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER', 'CHEF')")
    @Operation(summary = "Deactivate an item")
    public ResponseEntity<Void> deactivateItem(@PathVariable UUID id) {
        itemService.deactivateItem(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List active items (paginated)")
    public ResponseEntity<Page<ItemResponse>> listActiveItems(Pageable pageable) {
        return ResponseEntity.ok(itemService.listActiveItems(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get item detail")
    public ResponseEntity<ItemResponse> getItem(@PathVariable UUID id) {
        return ResponseEntity.ok(itemService.getItem(id));
    }

    @GetMapping("/by-code")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get item by code")
    public ResponseEntity<ItemResponse> getItemByCode(
            @RequestParam UUID outletId,
            @RequestParam String code) {
        return ResponseEntity.ok(itemService.getItemByCode(outletId, code));
    }
}
