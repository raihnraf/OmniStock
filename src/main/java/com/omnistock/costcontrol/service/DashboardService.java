package com.omnistock.costcontrol.service;

import com.omnistock.costcontrol.dto.*;
import com.omnistock.costcontrol.repository.DashboardRepository;
import com.omnistock.shared.service.SalesQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class DashboardService {

    private final DashboardRepository dashboardRepository;
    private final CostAnalysisService costAnalysisService;
    private final OutletCostComparisonService outletComparisonService;
    private final SalesQueryService salesQueryService;
    private final RecipeCostingService recipeCostingService;

    public DashboardService(DashboardRepository dashboardRepository,
                            CostAnalysisService costAnalysisService,
                            OutletCostComparisonService outletComparisonService,
                            SalesQueryService salesQueryService,
                            RecipeCostingService recipeCostingService) {
        this.dashboardRepository = dashboardRepository;
        this.costAnalysisService = costAnalysisService;
        this.outletComparisonService = outletComparisonService;
        this.salesQueryService = salesQueryService;
        this.recipeCostingService = recipeCostingService;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(UUID outletId, LocalDate startDate, LocalDate endDate, int topWasteLimit) {
        return new DashboardResponse(
            outletId,
            startDate,
            endDate,
            getDailyFoodCost(outletId, startDate, endDate),
            getTopWastedItems(outletId, topWasteLimit),
            getPurchaseTrend(outletId, startDate, endDate),
            outletComparisonService.compareOutlets(startDate, endDate)
        );
    }

    @Transactional(readOnly = true)
    public DailyFoodCostResponse getDailyFoodCost(UUID outletId, LocalDate startDate, LocalDate endDate) {
        Instant start = startDate.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<Object[]> rows = dashboardRepository.getDailyStockOutCost(outletId, start, end);
        List<DailyCostEntry> entries = new ArrayList<>();

        for (Object[] row : rows) {
            LocalDate date = ((java.sql.Date) row[0]).toLocalDate();
            BigDecimal totalCost = new BigDecimal(row[1].toString());
            entries.add(new DailyCostEntry(date, totalCost, BigDecimal.ZERO));
        }

        return new DailyFoodCostResponse(entries);
    }

    @Transactional(readOnly = true)
    public TopWastedItemsResponse getTopWastedItems(UUID outletId, int limit) {
        Instant now = Instant.now();
        Instant thirtyDaysAgo = now.minusSeconds(30L * 24 * 60 * 60);

        List<Object[]> rows = dashboardRepository.getTopWastedItems(outletId, thirtyDaysAgo, now, limit);
        List<WastedItemEntry> items = new ArrayList<>();

        for (Object[] row : rows) {
            UUID itemId = (UUID) row[0];
            String itemName = (String) row[1];
            String itemCode = (String) row[2];
            BigDecimal varianceQty = new BigDecimal(row[3].toString());
            BigDecimal varianceValue = new BigDecimal(row[4].toString());
            BigDecimal variancePct = varianceQty.abs().multiply(BigDecimal.valueOf(100));

            items.add(new WastedItemEntry(itemId, itemName, itemCode, varianceQty, varianceValue, variancePct));
        }

        return new TopWastedItemsResponse(items);
    }

    @Transactional(readOnly = true)
    public PurchaseTrendResponse getPurchaseTrend(UUID outletId, LocalDate startDate, LocalDate endDate) {
        Instant start = startDate.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<Object[]> rows = dashboardRepository.getDailyPurchaseTrend(outletId, start, end);
        List<PurchaseTrendEntry> entries = new ArrayList<>();

        for (Object[] row : rows) {
            LocalDate date = ((java.sql.Date) row[0]).toLocalDate();
            BigDecimal totalValue = new BigDecimal(row[1].toString());
            int receiptCount = ((Number) row[2]).intValue();
            entries.add(new PurchaseTrendEntry(date, totalValue, receiptCount));
        }

        return new PurchaseTrendResponse(entries);
    }
}
