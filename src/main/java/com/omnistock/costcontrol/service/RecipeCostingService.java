package com.omnistock.costcontrol.service;

import com.omnistock.costcontrol.domain.Recipe;
import com.omnistock.costcontrol.domain.RecipeLineItem;
import com.omnistock.costcontrol.dto.RecipeCostResponse;
import com.omnistock.costcontrol.dto.RecipeLineCostResponse;
import com.omnistock.costcontrol.repository.RecipeLineItemRepository;
import com.omnistock.costcontrol.repository.RecipeRepository;
import com.omnistock.shared.service.IngredientCostQueryService;
import com.omnistock.shared.service.ItemQueryService;
import com.omnistock.shared.service.UnitConversionQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class RecipeCostingService {

    private final RecipeRepository recipeRepository;
    private final RecipeLineItemRepository recipeLineItemRepository;
    private final UnitConversionQueryService unitConversionQueryService;
    private final IngredientCostQueryService ingredientCostQueryService;
    private final ItemQueryService itemQueryService;

    public RecipeCostingService(RecipeRepository recipeRepository,
                                RecipeLineItemRepository recipeLineItemRepository,
                                UnitConversionQueryService unitConversionQueryService,
                                IngredientCostQueryService ingredientCostQueryService,
                                ItemQueryService itemQueryService) {
        this.recipeRepository = recipeRepository;
        this.recipeLineItemRepository = recipeLineItemRepository;
        this.unitConversionQueryService = unitConversionQueryService;
        this.ingredientCostQueryService = ingredientCostQueryService;
        this.itemQueryService = itemQueryService;
    }

    @Transactional(readOnly = true)
    public RecipeCostResponse calculateCost(UUID recipeId, UUID outletId) {
        Recipe recipe = recipeRepository.findByIdAndOutletIdAndIsActiveTrue(recipeId, outletId)
            .orElseThrow(() -> new IllegalArgumentException("Recipe not found: " + recipeId));

        List<RecipeLineItem> lineItems = recipeLineItemRepository.findByRecipeId(recipeId);

        BigDecimal totalCost = BigDecimal.ZERO;
        List<RecipeLineCostResponse> lineCosts = new ArrayList<>();

        for (RecipeLineItem line : lineItems) {
            BigDecimal weightedAvgCost = ingredientCostQueryService.getWeightedAverageCost(line.getItemId(), outletId);

            String itemName = itemQueryService.getItemName(line.getItemId());
            String baseUnit = itemQueryService.getItemBaseUnit(line.getItemId());

            BigDecimal quantityInBaseUnit = unitConversionQueryService.convert(
                line.getItemId(), line.getUnit(), baseUnit, line.getQuantity());

            BigDecimal lineCost = quantityInBaseUnit.multiply(weightedAvgCost)
                .setScale(4, RoundingMode.HALF_UP);

            totalCost = totalCost.add(lineCost);

            lineCosts.add(new RecipeLineCostResponse(
                line.getItemId(),
                itemName,
                line.getQuantity(),
                line.getUnit(),
                weightedAvgCost,
                lineCost
            ));
        }

        BigDecimal sellingPrice = recipe.getSellingPrice();
        BigDecimal foodCostPct = sellingPrice.compareTo(BigDecimal.ZERO) > 0
            ? totalCost.divide(sellingPrice, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100))
            : BigDecimal.ZERO;

        BigDecimal margin = sellingPrice.subtract(totalCost);

        BigDecimal yieldAdjustedCost = totalCost.divide(recipe.getYieldQuantity(), 4, RoundingMode.HALF_UP);

        return new RecipeCostResponse(
            recipeId,
            recipe.getName(),
            totalCost,
            yieldAdjustedCost,
            foodCostPct,
            margin,
            null,
            lineCosts
        );
    }

    public BigDecimal calculateRecommendedSellingPrice(BigDecimal totalCost, BigDecimal targetFoodCostPct) {
        BigDecimal divisor = BigDecimal.ONE.subtract(targetFoodCostPct.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        if (divisor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Target food cost % must be less than 100");
        }
        return totalCost.divide(divisor, 2, RoundingMode.HALF_UP);
    }
}
