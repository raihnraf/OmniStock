package com.omnistock.shared.api;

import com.omnistock.shared.dto.OutletRequest;
import com.omnistock.shared.dto.OutletResponse;
import com.omnistock.shared.service.OutletService;
import io.swagger.v3.oas.annotations.Operation;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/outlets")
@Tag(name = "Outlet Management", description = "Outlet CRUD endpoints")
public class OutletController {

    private final OutletService outletService;

    public OutletController(OutletService outletService) {
        this.outletService = outletService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new outlet")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Outlet created"),
        @ApiResponse(responseCode = "400", description = "Invalid request"),
        @ApiResponse(responseCode = "403", description = "Admin only")
    })
    public ResponseEntity<OutletResponse> createOutlet(@Valid @RequestBody OutletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(outletService.createOutlet(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update an outlet")
    public ResponseEntity<OutletResponse> updateOutlet(@PathVariable UUID id, @Valid @RequestBody OutletRequest request) {
        return ResponseEntity.ok(outletService.updateOutlet(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Deactivate an outlet")
    public ResponseEntity<Void> deactivateOutlet(@PathVariable UUID id) {
        outletService.deactivateOutlet(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List active outlets")
    public ResponseEntity<List<OutletResponse>> listOutlets() {
        return ResponseEntity.ok(outletService.listActiveOutlets());
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get outlet detail")
    public ResponseEntity<OutletResponse> getOutlet(@PathVariable UUID id) {
        return ResponseEntity.ok(outletService.getOutlet(id));
    }
}
