package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PurchaseTrendResponse(
    List<PurchaseTrendEntry> entries
) {}
