package com.omnistock.costcontrol.service;

import com.omnistock.costcontrol.domain.Recipe;
import com.omnistock.costcontrol.dto.CogsReportResponse;
import com.omnistock.costcontrol.dto.RecipeCostResponse;
import com.omnistock.costcontrol.dto.TheoreticalVsActualResponse;
import com.omnistock.costcontrol.repository.RecipeRepository;
import com.omnistock.shared.service.IngredientCostQueryService;
import com.omnistock.shared.service.ItemQueryService;
import com.omnistock.shared.service.PurchaseQueryService;
import com.omnistock.shared.service.SalesQueryService;
import com.omnistock.shared.service.StockBalanceQueryService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
public class CostAnalysisService {

    private final RecipeCostingService recipeCostingService;
    private final SalesQueryService salesQueryService;
    private final PurchaseQueryService purchaseQueryService;
    private final IngredientCostQueryService ingredientCostQueryService;
    private final RecipeRepository recipeRepository;
    private final ItemQueryService itemQueryService;
    private final StockBalanceQueryService stockBalanceQueryService;

    public CostAnalysisService(RecipeCostingService recipeCostingService,
                               SalesQueryService salesQueryService,
                               PurchaseQueryService purchaseQueryService,
                               IngredientCostQueryService ingredientCostQueryService,
                               RecipeRepository recipeRepository,
                               ItemQueryService itemQueryService,
                               StockBalanceQueryService stockBalanceQueryService) {
        this.recipeCostingService = recipeCostingService;
        this.salesQueryService = salesQueryService;
        this.purchaseQueryService = purchaseQueryService;
        this.ingredientCostQueryService = ingredientCostQueryService;
        this.recipeRepository = recipeRepository;
        this.itemQueryService = itemQueryService;
        this.stockBalanceQueryService = stockBalanceQueryService;
    }

    @Transactional(readOnly = true)
    public TheoreticalVsActualResponse calculateTheoreticalVsActual(UUID outletId, LocalDate start, LocalDate end) {
        List<Recipe> recipes = recipeRepository.findByOutletIdAndIsActiveTrue(outletId, Pageable.unpaged())
                .getContent();

        BigDecimal theoreticalCost = BigDecimal.ZERO;
        for (Recipe recipe : recipes) {
            BigDecimal unitsSold = salesQueryService.getTotalSalesByRecipe(outletId, recipe.getId(), start, end);
            if (unitsSold.compareTo(BigDecimal.ZERO) > 0) {
                RecipeCostResponse cost = recipeCostingService.calculateCost(recipe.getId(), outletId);
                theoreticalCost = theoreticalCost.add(cost.totalCost().multiply(unitsSold));
            }
        }

        CogsReportResponse cogs = calculateCOGS(outletId, start, end);
        BigDecimal actualCost = cogs.cogs();

        BigDecimal variance = theoreticalCost.subtract(actualCost);
        BigDecimal variancePct = theoreticalCost.compareTo(BigDecimal.ZERO) > 0
            ? variance.divide(theoreticalCost, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100))
            : BigDecimal.ZERO;

        String interpretation = variance.compareTo(BigDecimal.ZERO) > 0 ? "Waste/Theft/Over-portioning"
            : variance.compareTo(BigDecimal.ZERO) < 0 ? "Under-portioning/Data Error"
            : "Exact Match";

        return new TheoreticalVsActualResponse(
            outletId, start, end, theoreticalCost, actualCost, variance, variancePct, interpretation);
    }

    @Transactional(readOnly = true)
    public CogsReportResponse calculateCOGS(UUID outletId, LocalDate start, LocalDate end) {
        BigDecimal beginningInventory = calculateInventoryValueAtDate(outletId, start);
        BigDecimal purchases = purchaseQueryService.getTotalPurchaseValue(outletId, start, end);
        BigDecimal endingInventory = calculateInventoryValueAtDate(outletId, end.plusDays(1));

        BigDecimal cogs = beginningInventory.add(purchases).subtract(endingInventory);

        return new CogsReportResponse(
            outletId, start, end, beginningInventory, purchases, endingInventory, cogs);
    }

    @Transactional(readOnly = true)
    public BigDecimal calculateInventoryValuation(UUID outletId, LocalDate asOfDate) {
        return calculateInventoryValueAtDate(outletId, asOfDate);
    }

    private BigDecimal calculateInventoryValueAtDate(UUID outletId, LocalDate date) {
        Instant cutoff = date.atStartOfDay(ZoneOffset.UTC).toInstant();
        List<ItemQueryService.ItemDetail> items = itemQueryService.getActiveItemsForOutlet(outletId);

        BigDecimal totalValue = BigDecimal.ZERO;
        for (ItemQueryService.ItemDetail item : items) {
            BigDecimal balance = stockBalanceQueryService.getBalanceAtDate(item.id(), outletId, cutoff);
            BigDecimal cost = ingredientCostQueryService.getWeightedAverageCost(item.id(), outletId);
            totalValue = totalValue.add(balance.multiply(cost));
        }
        return totalValue;
    }
}
