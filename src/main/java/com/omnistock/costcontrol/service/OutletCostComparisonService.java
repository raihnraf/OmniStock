package com.omnistock.costcontrol.service;

import com.omnistock.costcontrol.dto.*;
import com.omnistock.shared.domain.Outlet;
import com.omnistock.shared.repository.OutletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class OutletCostComparisonService {

    private final OutletRepository outletRepository;
    private final CostAnalysisService costAnalysisService;

    public OutletCostComparisonService(OutletRepository outletRepository,
                                       CostAnalysisService costAnalysisService) {
        this.outletRepository = outletRepository;
        this.costAnalysisService = costAnalysisService;
    }

    @Transactional(readOnly = true)
    public OutletCostComparisonResponse compareOutlets(LocalDate start, LocalDate end) {
        List<Outlet> outlets = outletRepository.findByIsActiveTrue();
        List<OutletCostEntry> entries = new ArrayList<>();

        for (Outlet outlet : outlets) {
            TheoreticalVsActualResponse tvs = costAnalysisService.calculateTheoreticalVsActual(
                outlet.getId(), start, end);

            entries.add(new OutletCostEntry(
                outlet.getId(),
                outlet.getName(),
                outlet.getType().name(),
                tvs.variancePercentage(),
                tvs.theoreticalFoodCost(),
                tvs.actualFoodCost(),
                tvs.costVariance(),
                0
            ));
        }

        entries.sort(Comparator.comparing(OutletCostEntry::foodCostPercentage));

        List<OutletCostEntry> ranked = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            OutletCostEntry e = entries.get(i);
            ranked.add(new OutletCostEntry(
                e.outletId(),
                e.outletName(),
                e.outletType(),
                e.foodCostPercentage(),
                e.theoreticalCost(),
                e.actualCost(),
                e.variance(),
                i + 1
            ));
        }

        return new OutletCostComparisonResponse(ranked);
    }
}
