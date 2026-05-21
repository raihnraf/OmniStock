package com.omnistock.shared.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface StockBalanceQueryService {
    BigDecimal getBalance(UUID itemId, UUID outletId);
    BigDecimal getBalanceAtDate(UUID itemId, UUID outletId, Instant cutoff);
}
