package com.omnistock.shared.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

public interface PurchaseQueryService {
    BigDecimal getTotalPurchaseValue(UUID outletId, LocalDate start, LocalDate end);
    Map<UUID, BigDecimal> getPurchaseValueByItem(UUID outletId, LocalDate start, LocalDate end);
}
