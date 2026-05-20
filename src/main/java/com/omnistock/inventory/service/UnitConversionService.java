package com.omnistock.inventory.service;

import com.omnistock.inventory.domain.Item;
import com.omnistock.inventory.domain.UnitConversion;
import com.omnistock.inventory.dto.UnitConversionResponse;
import com.omnistock.inventory.mapper.UnitConversionMapper;
import com.omnistock.inventory.repository.ItemRepository;
import com.omnistock.inventory.repository.UnitConversionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class UnitConversionService {

    private final UnitConversionRepository unitConversionRepository;
    private final ItemRepository itemRepository;
    private final UnitConversionMapper unitConversionMapper;

    public UnitConversionService(UnitConversionRepository unitConversionRepository,
                                 ItemRepository itemRepository,
                                 UnitConversionMapper unitConversionMapper) {
        this.unitConversionRepository = unitConversionRepository;
        this.itemRepository = itemRepository;
        this.unitConversionMapper = unitConversionMapper;
    }

    @Transactional(readOnly = true)
    public BigDecimal convert(UUID itemId, String fromUnit, String toUnit, BigDecimal quantity) {
        if (fromUnit.equals(toUnit)) {
            return quantity;
        }

        var direct = unitConversionRepository.findByItemIdAndFromUnitAndToUnit(itemId, fromUnit, toUnit);
        if (direct.isPresent()) {
            return quantity.multiply(direct.get().getFactor());
        }

        var reverse = unitConversionRepository.findByItemIdAndFromUnitAndToUnit(itemId, toUnit, fromUnit);
        if (reverse.isPresent()) {
            return quantity.divide(reverse.get().getFactor(), 6, java.math.RoundingMode.HALF_UP);
        }

        throw new IllegalArgumentException(
                "No conversion path from " + fromUnit + " to " + toUnit + " for item " + itemId);
    }

    @Transactional
    public void createConversion(UUID itemId, String fromUnit, String toUnit, BigDecimal factor) {
        if (factor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Conversion factor must be greater than zero");
        }

        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));

        UnitConversion conversion = UnitConversion.create(item, fromUnit, toUnit, factor);
        unitConversionRepository.save(conversion);
    }

    @Transactional(readOnly = true)
    public List<UnitConversionResponse> getConversionsForItem(UUID itemId) {
        List<UnitConversion> conversions = unitConversionRepository.findByItemId(itemId);
        return conversions.stream()
                .map(unitConversionMapper::toResponse)
                .toList();
    }
}
