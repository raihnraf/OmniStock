package com.omnistock.inventory.service;

import com.omnistock.inventory.domain.MovementType;
import com.omnistock.inventory.domain.StockMovement;
import com.omnistock.inventory.repository.StockMovementRepository;
import com.omnistock.shared.service.IngredientCostQueryService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class IngredientCostQueryServiceImpl implements IngredientCostQueryService {

    private final StockMovementRepository stockMovementRepository;

    public IngredientCostQueryServiceImpl(StockMovementRepository stockMovementRepository) {
        this.stockMovementRepository = stockMovementRepository;
    }

    @Override
    public BigDecimal getWeightedAverageCost(UUID itemId, UUID outletId) {
        List<StockMovement> stockIns = stockMovementRepository
            .findByItemIdAndOutletIdAndMovementTypeOrderByCreatedAtDesc(
                itemId, outletId, MovementType.STOCK_IN);

        if (stockIns.isEmpty()) return BigDecimal.ZERO;

        BigDecimal totalCost = BigDecimal.ZERO;
        BigDecimal totalQty = BigDecimal.ZERO;

        for (StockMovement movement : stockIns) {
            BigDecimal qty = movement.getQuantity();
            BigDecimal cost = movement.getUnitCost();
            if (cost != null && qty != null) {
                totalCost = totalCost.add(qty.multiply(cost));
                totalQty = totalQty.add(qty);
            }
        }

        if (totalQty.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return totalCost.divide(totalQty, 4, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal getLatestPurchasePrice(UUID itemId, UUID outletId) {
        List<StockMovement> stockIns = stockMovementRepository
            .findByItemIdAndOutletIdAndMovementTypeOrderByCreatedAtDesc(
                itemId, outletId, MovementType.STOCK_IN);

        if (stockIns.isEmpty()) return BigDecimal.ZERO;
        StockMovement latest = stockIns.get(0);
        return latest.getUnitCost() != null ? latest.getUnitCost() : BigDecimal.ZERO;
    }
}
