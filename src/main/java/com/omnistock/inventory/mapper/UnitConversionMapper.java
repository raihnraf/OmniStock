package com.omnistock.inventory.mapper;

import com.omnistock.inventory.domain.UnitConversion;
import com.omnistock.inventory.dto.UnitConversionResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UnitConversionMapper {

    @Mapping(target = "itemId", source = "unitConversion.item.id")
    @Mapping(target = "itemName", source = "unitConversion.item.name")
    UnitConversionResponse toResponse(UnitConversion unitConversion);
}
