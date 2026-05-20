package com.omnistock.inventory.service;

import com.omnistock.inventory.domain.Item;
import com.omnistock.inventory.domain.ItemParLevel;
import com.omnistock.inventory.domain.LowStockAlert;
import com.omnistock.inventory.dto.LowStockAlertResponse;
import com.omnistock.inventory.mapper.LowStockMapper;
import com.omnistock.inventory.repository.ItemParLevelRepository;
import com.omnistock.inventory.repository.ItemRepository;
import com.omnistock.inventory.repository.LowStockAlertRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class LowStockService {

    private final ItemParLevelRepository itemParLevelRepository;
    private final LowStockAlertRepository lowStockAlertRepository;
    private final StockBalanceService stockBalanceService;
    private final ItemRepository itemRepository;
    private final LowStockMapper lowStockMapper;

    public LowStockService(ItemParLevelRepository itemParLevelRepository,
                           LowStockAlertRepository lowStockAlertRepository,
                           StockBalanceService stockBalanceService,
                           ItemRepository itemRepository,
                           LowStockMapper lowStockMapper) {
        this.itemParLevelRepository = itemParLevelRepository;
        this.lowStockAlertRepository = lowStockAlertRepository;
        this.stockBalanceService = stockBalanceService;
        this.itemRepository = itemRepository;
        this.lowStockMapper = lowStockMapper;
    }

    @Transactional(readOnly = true)
    public List<LowStockAlertResponse> getLowStockItems(UUID outletId) {
        List<ItemParLevel> parLevels = itemParLevelRepository.findByOutletId(outletId);

        return parLevels.stream()
                .map(parLevel -> {
                    BigDecimal balance = stockBalanceService.getBalance(parLevel.getItem().getId(), outletId);
                    if (balance.compareTo(parLevel.getMinLevel()) < 0) {
                        return computeAlert(parLevel, balance);
                    }
                    return null;
                })
                .filter(alert -> alert != null)
                .sorted(Comparator.comparing(a -> {
                    if (a.minLevel().compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
                    return a.currentBalance().divide(a.minLevel(), 4, java.math.RoundingMode.HALF_UP);
                }))
                .toList();
    }

    @Transactional
    public void setParLevel(UUID itemId, UUID outletId, BigDecimal minLevel, BigDecimal maxLevel) {
        if (maxLevel.compareTo(minLevel) < 0) {
            throw new IllegalArgumentException("Max level must be >= min level");
        }

        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));

        var outlet = item.getOutlet();
        var existing = itemParLevelRepository.findByItemIdAndOutletId(itemId, outletId);

        if (existing.isPresent()) {
            ItemParLevel parLevel = existing.get();
            parLevel.updateLevels(minLevel, maxLevel);
            itemParLevelRepository.save(parLevel);
        } else {
            ItemParLevel parLevel = ItemParLevel.create(item, outlet, minLevel, maxLevel);
            itemParLevelRepository.save(parLevel);
        }
    }

    @Transactional
    public void acknowledgeAlert(UUID alertId) {
        LowStockAlert alert = lowStockAlertRepository.findById(alertId)
                .orElseThrow(() -> new IllegalArgumentException("Alert not found: " + alertId));
        alert.acknowledge();
        lowStockAlertRepository.save(alert);
    }

    @Transactional
    public void resolveAlert(UUID alertId) {
        LowStockAlert alert = lowStockAlertRepository.findById(alertId)
                .orElseThrow(() -> new IllegalArgumentException("Alert not found: " + alertId));
        alert.resolve();
        lowStockAlertRepository.save(alert);
    }

    @Transactional(readOnly = true)
    public List<ItemParLevel> getParLevelsForOutlet(UUID outletId) {
        return itemParLevelRepository.findByOutletId(outletId);
    }

    private LowStockAlertResponse computeAlert(ItemParLevel parLevel, BigDecimal balance) {
        BigDecimal suggestedReorder = parLevel.getMaxLevel().subtract(balance);

        LowStockAlert alert = LowStockAlert.create(
                parLevel.getItem(),
                parLevel.getOutlet(),
                balance,
                parLevel.getMinLevel(),
                suggestedReorder
        );

        return lowStockMapper.toResponse(alert);
    }
}
