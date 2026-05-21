package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record WastedItemEntry(
    UUID itemId,
    String itemName,
    String itemCode,
    BigDecimal varianceQty,
    BigDecimal varianceValue,
    BigDecimal variancePercentage
) {}
