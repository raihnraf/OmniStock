package com.omnistock.costcontrol.service;

import com.omnistock.costcontrol.domain.SalesEntry;
import com.omnistock.costcontrol.repository.SalesEntryRepository;
import com.omnistock.shared.service.SalesQueryService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SalesQueryServiceImpl implements SalesQueryService {

    private final SalesEntryRepository salesEntryRepository;

    public SalesQueryServiceImpl(SalesEntryRepository salesEntryRepository) {
        this.salesEntryRepository = salesEntryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getTotalSalesByRecipe(UUID outletId, UUID recipeId, LocalDate start, LocalDate end) {
        List<SalesEntry> entries = salesEntryRepository
            .findByOutletIdAndRecipeIdAndSaleDateBetween(outletId, recipeId, start, end);

        return entries.stream()
            .map(SalesEntry::getQuantitySold)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, BigDecimal> getTotalSalesByRecipeGrouped(UUID outletId, LocalDate start, LocalDate end) {
        List<SalesEntry> entries = salesEntryRepository
            .findByOutletIdAndSaleDateBetween(outletId, start, end, Pageable.unpaged())
            .getContent();

        Map<UUID, BigDecimal> grouped = new HashMap<>();
        for (SalesEntry entry : entries) {
            grouped.merge(entry.getRecipeId(), entry.getQuantitySold(), BigDecimal::add);
        }
        return grouped;
    }
}
