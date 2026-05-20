package com.omnistock.inventory.service;

import com.omnistock.inventory.domain.OpnameItem;
import com.omnistock.inventory.domain.OpnameSession;
import com.omnistock.inventory.domain.OpnameStatus;
import com.omnistock.inventory.dto.VarianceItemResponse;
import com.omnistock.inventory.dto.VarianceReportResponse;
import com.omnistock.inventory.repository.OpnameItemRepository;
import com.omnistock.inventory.repository.OpnameSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class VarianceService {

    private static final Set<OpnameStatus> REPORTABLE_STATUSES = Set.of(
            OpnameStatus.APPROVED, OpnameStatus.ADJUSTED);

    private final OpnameItemRepository opnameItemRepository;
    private final OpnameSessionRepository opnameSessionRepository;

    public VarianceService(OpnameItemRepository opnameItemRepository,
                           OpnameSessionRepository opnameSessionRepository) {
        this.opnameItemRepository = opnameItemRepository;
        this.opnameSessionRepository = opnameSessionRepository;
    }

    @Transactional(readOnly = true)
    public VarianceReportResponse generateVarianceReport(UUID sessionId) {
        OpnameSession session = opnameSessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Opname session not found: " + sessionId));

        if (!REPORTABLE_STATUSES.contains(session.getStatus())) {
            throw new IllegalStateException("Variance report only available for APPROVED or ADJUSTED sessions");
        }

        List<OpnameItem> items = opnameItemRepository.findByOpnameSessionIdOrderByVarianceValueAsc(sessionId);

        List<VarianceItemResponse> itemResponses = items.stream()
                .map(this::toVarianceItemResponse)
                .toList();

        BigDecimal totalVarianceValue = itemResponses.stream()
                .map(VarianceItemResponse::varianceValue)
                .filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new VarianceReportResponse(
                session.getId(),
                session.getOutlet().getName(),
                session.getPeriodStart(),
                session.getPeriodEnd(),
                totalVarianceValue,
                items.size(),
                itemResponses
        );
    }

    @Transactional(readOnly = true)
    public List<VarianceItemResponse> getTopVarianceItems(UUID outletId, int limit) {
        List<OpnameSession> sessions = opnameSessionRepository
                .findByOutletIdAndStatusOrderByCreatedAtDesc(outletId, OpnameStatus.ADJUSTED);

        return sessions.stream()
                .flatMap(s -> opnameItemRepository.findByOpnameSessionId(s.getId()).stream())
                .map(this::toVarianceItemResponse)
                .sorted((a, b) -> {
                    BigDecimal va = a.varianceValue() != null ? a.varianceValue().abs() : BigDecimal.ZERO;
                    BigDecimal vb = b.varianceValue() != null ? b.varianceValue().abs() : BigDecimal.ZERO;
                    return vb.compareTo(va);
                })
                .limit(limit)
                .toList();
    }

    private VarianceItemResponse toVarianceItemResponse(OpnameItem item) {
        BigDecimal variancePercentage = BigDecimal.ZERO;
        if (item.getSystemQuantity().compareTo(BigDecimal.ZERO) != 0) {
            variancePercentage = item.getVariance()
                    .divide(item.getSystemQuantity(), 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100));
        }

        return new VarianceItemResponse(
                item.getItem().getName(),
                item.getItem().getCode(),
                item.getItem().getBaseUnit(),
                item.getSystemQuantity(),
                item.getPhysicalQuantity(),
                item.getVariance(),
                variancePercentage,
                item.getUnitCost(),
                item.getVarianceValue()
        );
    }
}
