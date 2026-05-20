package com.omnistock.inventory.mapper;

import com.omnistock.inventory.domain.LowStockAlert;
import com.omnistock.inventory.dto.LowStockAlertResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface LowStockMapper {

    @Mapping(target = "itemId", source = "alert.item.id")
    @Mapping(target = "itemName", source = "alert.item.name")
    @Mapping(target = "itemCode", source = "alert.item.code")
    @Mapping(target = "baseUnit", source = "alert.item.baseUnit")
    @Mapping(target = "alertStatus", source = "alert.alertStatus")
    LowStockAlertResponse toResponse(LowStockAlert alert);
}
