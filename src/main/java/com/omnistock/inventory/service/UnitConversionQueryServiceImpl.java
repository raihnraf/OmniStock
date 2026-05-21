package com.omnistock.inventory.service;

import com.omnistock.shared.service.UnitConversionQueryService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class UnitConversionQueryServiceImpl implements UnitConversionQueryService {

    private final UnitConversionService unitConversionService;

    public UnitConversionQueryServiceImpl(UnitConversionService unitConversionService) {
        this.unitConversionService = unitConversionService;
    }

    @Override
    public BigDecimal convert(UUID itemId, String fromUnit, String toUnit, BigDecimal quantity) {
        return unitConversionService.convert(itemId, fromUnit, toUnit, quantity);
    }
}
