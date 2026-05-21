package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record VarianceItemDetail(
    UUID itemId,
    String itemName,
    BigDecimal theoreticalUsage,
    BigDecimal actualUsage,
    BigDecimal varianceQty,
    BigDecimal varianceValue,
    String interpretation
) {}
