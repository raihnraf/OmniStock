package com.omnistock.inventory.repository;

import com.omnistock.inventory.domain.UnitConversion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UnitConversionRepository extends JpaRepository<UnitConversion, UUID> {

    Optional<UnitConversion> findByItemIdAndFromUnitAndToUnit(UUID itemId, String fromUnit, String toUnit);

    List<UnitConversion> findByItemId(UUID itemId);
}
