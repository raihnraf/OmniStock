package com.omnistock.costcontrol.api;

import com.omnistock.costcontrol.dto.RecipeRequest;
import com.omnistock.costcontrol.dto.RecipeResponse;
import com.omnistock.costcontrol.service.RecipeService;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/costcontrol/recipes")
@Tag(name = "Cost Control - Recipes", description = "Recipe CRUD endpoints (RCPE-01, RCPE-02)")
public class RecipeController {

    private final RecipeService recipeService;

    public RecipeController(RecipeService recipeService) {
        this.recipeService = recipeService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CHEF')")
    @Operation(summary = "Create a new recipe with ingredient lines (RCPE-01)")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Recipe created"),
        @ApiResponse(responseCode = "400", description = "Invalid request"),
        @ApiResponse(responseCode = "403", description = "Insufficient role")
    })
    public ResponseEntity<RecipeResponse> createRecipe(
            @RequestParam UUID outletId,
            @Valid @RequestBody RecipeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(recipeService.createRecipe(outletId, request));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List active recipes for outlet (paginated)")
    public ResponseEntity<Page<RecipeResponse>> listRecipes(
            @RequestParam UUID outletId,
            Pageable pageable) {
        return ResponseEntity.ok(recipeService.listRecipes(outletId, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get recipe detail with ingredient lines")
    public ResponseEntity<RecipeResponse> getRecipe(
            @PathVariable UUID id,
            @RequestParam UUID outletId) {
        return ResponseEntity.ok(recipeService.getRecipe(outletId, id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CHEF')")
    @Operation(summary = "Update recipe")
    public ResponseEntity<RecipeResponse> updateRecipe(
            @PathVariable UUID id,
            @RequestParam UUID outletId,
            @Valid @RequestBody RecipeRequest request) {
        return ResponseEntity.ok(recipeService.updateRecipe(outletId, id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CHEF')")
    @Operation(summary = "Deactivate recipe")
    public ResponseEntity<Void> deactivateRecipe(
            @PathVariable UUID id,
            @RequestParam UUID outletId) {
        recipeService.deactivateRecipe(outletId, id);
        return ResponseEntity.noContent().build();
    }
}
