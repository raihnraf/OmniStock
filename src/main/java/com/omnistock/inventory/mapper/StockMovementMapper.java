package com.omnistock.inventory.mapper;

import com.omnistock.inventory.domain.StockMovement;
import com.omnistock.inventory.dto.StockMovementResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface StockMovementMapper {

    @Mapping(target = "itemName", source = "movement.item.name")
    @Mapping(target = "itemCode", source = "movement.item.code")
    @Mapping(target = "outletName", source = "movement.outlet.name")
    @Mapping(target = "createdBy", ignore = true)
    StockMovementResponse toResponse(StockMovement movement);

    default String createdBy(StockMovement movement) {
        return movement.getCreatedBy() != null ? movement.getCreatedBy().getEmail() : null;
    }
}
