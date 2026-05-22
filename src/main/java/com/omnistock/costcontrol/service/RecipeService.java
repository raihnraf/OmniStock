package com.omnistock.costcontrol.service;

import com.omnistock.costcontrol.domain.Recipe;
import com.omnistock.costcontrol.domain.RecipeLineItem;
import com.omnistock.costcontrol.dto.RecipeLineItemResponse;
import com.omnistock.costcontrol.dto.RecipeRequest;
import com.omnistock.costcontrol.dto.RecipeResponse;
import com.omnistock.costcontrol.mapper.RecipeMapper;
import com.omnistock.costcontrol.repository.RecipeLineItemRepository;
import com.omnistock.costcontrol.repository.RecipeRepository;
import com.omnistock.shared.domain.AuditActionType;
import com.omnistock.shared.domain.AuditRecord;
import com.omnistock.shared.repository.AuditRecordRepository;
import com.omnistock.shared.repository.OutletRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class RecipeService {

    private final RecipeRepository recipeRepository;
    private final RecipeLineItemRepository recipeLineItemRepository;
    private final RecipeMapper recipeMapper;
    private final OutletRepository outletRepository;
    private final AuditRecordRepository auditRecordRepository;

    public RecipeService(RecipeRepository recipeRepository,
                         RecipeLineItemRepository recipeLineItemRepository,
                         RecipeMapper recipeMapper,
                         OutletRepository outletRepository,
                         AuditRecordRepository auditRecordRepository) {
        this.recipeRepository = recipeRepository;
        this.recipeLineItemRepository = recipeLineItemRepository;
        this.recipeMapper = recipeMapper;
        this.outletRepository = outletRepository;
        this.auditRecordRepository = auditRecordRepository;
    }

    @Transactional
    public RecipeResponse createRecipe(UUID outletId, RecipeRequest request) {
        outletRepository.findByIdAndIsActiveTrue(outletId)
            .orElseThrow(() -> new IllegalArgumentException("Outlet not found: " + outletId));

        Recipe recipe = Recipe.create(
            outletId,
            request.name(),
            request.category(),
            request.sellingPrice(),
            request.yieldQuantity(),
            request.yieldUnit()
        );

        for (var lineReq : request.lineItems()) {
            RecipeLineItem lineItem = RecipeLineItem.create(
                lineReq.itemId(),
                lineReq.quantity(),
                lineReq.unit()
            );
            recipe.addLineItem(lineItem);
        }

        recipe = recipeRepository.save(recipe);
        createAudit(AuditActionType.RECIPE_CREATE, recipe.getId());

        return toResponseWithLineItems(recipe);
    }

    @Transactional(readOnly = true)
    public RecipeResponse getRecipe(UUID outletId, UUID recipeId) {
        Recipe recipe = recipeRepository.findByIdAndOutletIdAndIsActiveTrue(recipeId, outletId)
            .orElseThrow(() -> new IllegalArgumentException("Recipe not found: " + recipeId));
        return toResponseWithLineItems(recipe);
    }

    @Transactional(readOnly = true)
    public Page<RecipeResponse> listRecipes(UUID outletId, Pageable pageable) {
        Page<Recipe> recipes = recipeRepository.findByOutletIdAndIsActiveTrue(outletId, pageable);
        return recipes.map(recipeMapper::toResponse);
    }

    @Transactional
    public RecipeResponse updateRecipe(UUID outletId, UUID recipeId, RecipeRequest request) {
        Recipe recipe = recipeRepository.findByIdAndOutletIdAndIsActiveTrue(recipeId, outletId)
            .orElseThrow(() -> new IllegalArgumentException("Recipe not found: " + recipeId));

        recipe.setName(request.name());
        recipe.setCategory(request.category());
        recipe.setSellingPrice(request.sellingPrice());
        recipe.setYieldQuantity(request.yieldQuantity());
        recipe.setYieldUnit(request.yieldUnit());

        recipe.getLineItems().clear();
        for (var lineReq : request.lineItems()) {
            RecipeLineItem lineItem = RecipeLineItem.create(
                lineReq.itemId(),
                lineReq.quantity(),
                lineReq.unit()
            );
            recipe.addLineItem(lineItem);
        }

        recipe = recipeRepository.save(recipe);
        createAudit(AuditActionType.RECIPE_UPDATE, recipe.getId());

        return toResponseWithLineItems(recipe);
    }

    @Transactional
    public void deactivateRecipe(UUID outletId, UUID recipeId) {
        Recipe recipe = recipeRepository.findByIdAndOutletIdAndIsActiveTrue(recipeId, outletId)
            .orElseThrow(() -> new IllegalArgumentException("Recipe not found: " + recipeId));
        recipe.setActive(false);
        recipeRepository.save(recipe);
        createAudit(AuditActionType.RECIPE_DELETE, recipe.getId());
    }

    private RecipeResponse toResponseWithLineItems(Recipe recipe) {
        RecipeResponse response = recipeMapper.toResponse(recipe);
        List<RecipeLineItemResponse> lineResponses = recipe.getLineItems().stream()
            .map(recipeMapper::toLineItemResponse)
            .toList();
        return new RecipeResponse(
            response.id(),
            response.outletId(),
            response.name(),
            response.category(),
            response.sellingPrice(),
            response.yieldQuantity(),
            response.yieldUnit(),
            response.totalCost(),
            response.foodCostPercentage(),
            response.margin(),
            response.recommendedSellingPrice(),
            response.createdAt(),
            response.updatedAt(),
            lineResponses
        );
    }

    private void createAudit(AuditActionType actionType, UUID entityId) {
        AuditRecord audit = AuditRecord.create(null, actionType, "Recipe", entityId);
        auditRecordRepository.save(audit);
    }
}
