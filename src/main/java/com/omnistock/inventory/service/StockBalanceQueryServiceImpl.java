package com.omnistock.inventory.service;

import com.omnistock.inventory.repository.StockMovementRepository;
import com.omnistock.shared.service.StockBalanceQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
public class StockBalanceQueryServiceImpl implements StockBalanceQueryService {

    private final StockMovementRepository stockMovementRepository;

    public StockBalanceQueryServiceImpl(StockMovementRepository stockMovementRepository) {
        this.stockMovementRepository = stockMovementRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getBalance(UUID itemId, UUID outletId) {
        return stockMovementRepository.sumQuantityByItemIdAndOutletId(itemId, outletId);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getBalanceAtDate(UUID itemId, UUID outletId, Instant cutoff) {
        return stockMovementRepository.sumQuantityByItemIdAndOutletIdBeforeDate(itemId, outletId, cutoff);
    }
}
