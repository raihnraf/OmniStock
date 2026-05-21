package com.omnistock.shared.service;

import java.math.BigDecimal;
import java.util.UUID;

public interface UnitConversionQueryService {
    BigDecimal convert(UUID itemId, String fromUnit, String toUnit, BigDecimal quantity);
}
