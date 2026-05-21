package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PurchaseTrendEntry(
    LocalDate date,
    BigDecimal totalPurchaseValue,
    int receiptCount
) {}
