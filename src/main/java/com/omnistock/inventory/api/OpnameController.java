package com.omnistock.inventory.api;

import com.omnistock.inventory.dto.OpnameItemRequest;
import com.omnistock.inventory.dto.OpnameItemResponse;
import com.omnistock.inventory.dto.OpnameSessionRequest;
import com.omnistock.inventory.dto.OpnameSessionResponse;
import com.omnistock.inventory.service.OpnameService;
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
@RequestMapping("/api/inventory/opname")
@Tag(name = "Stock Opname", description = "Physical count workflow endpoints")
public class OpnameController {

    private final OpnameService opnameService;

    public OpnameController(OpnameService opnameService) {
        this.opnameService = opnameService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER', 'CHEF')")
    @Operation(summary = "Create an opname session")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Session created"),
        @ApiResponse(responseCode = "400", description = "Invalid request")
    })
    public ResponseEntity<OpnameSessionResponse> createSession(
            @RequestParam UUID outletId,
            @Valid @RequestBody OpnameSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(opnameService.createSession(outletId, request));
    }

    @PostMapping("/{sessionId}/items")
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER', 'CHEF')")
    @Operation(summary = "Record physical count for an item")
    public ResponseEntity<OpnameItemResponse> recordCount(
            @PathVariable UUID sessionId,
            @Valid @RequestBody OpnameItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(opnameService.recordCount(sessionId, request));
    }

    @PutMapping("/{sessionId}/submit")
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER', 'CHEF')")
    @Operation(summary = "Submit opname session")
    public ResponseEntity<OpnameSessionResponse> submitSession(@PathVariable UUID sessionId) {
        return ResponseEntity.ok(opnameService.submitSession(sessionId));
    }

    @PutMapping("/{sessionId}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER')")
    @Operation(summary = "Approve session and create adjustment movements")
    public ResponseEntity<OpnameSessionResponse> approveSession(@PathVariable UUID sessionId) {
        return ResponseEntity.ok(opnameService.approveSession(sessionId));
    }

    @PutMapping("/{sessionId}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'OUTLET_MANAGER', 'CHEF')")
    @Operation(summary = "Cancel opname session")
    public ResponseEntity<OpnameSessionResponse> cancelSession(@PathVariable UUID sessionId) {
        return ResponseEntity.ok(opnameService.cancelSession(sessionId));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List opname sessions (paginated)")
    public ResponseEntity<Page<OpnameSessionResponse>> listSessions(
            @RequestParam UUID outletId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(opnameService.listSessions(outletId, page, size));
    }

    @GetMapping("/{sessionId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get session detail")
    public ResponseEntity<OpnameSessionResponse> getSession(@PathVariable UUID sessionId) {
        return ResponseEntity.ok(opnameService.getSession(sessionId));
    }

    @GetMapping("/{sessionId}/items")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List counted items in a session")
    public ResponseEntity<List<OpnameItemResponse>> getSessionItems(@PathVariable UUID sessionId) {
        return ResponseEntity.ok(opnameService.getSessionItems(sessionId));
    }
}
