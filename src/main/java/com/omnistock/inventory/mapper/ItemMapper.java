package com.omnistock.inventory.mapper;

import com.omnistock.inventory.domain.Item;
import com.omnistock.inventory.dto.ItemRequest;
import com.omnistock.inventory.dto.ItemResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ItemMapper {

    @Mapping(target = "outletId", source = "item.outlet.id")
    @Mapping(target = "outletName", source = "item.outlet.name")
    @Mapping(target = "isActive", source = "item.active")
    ItemResponse toResponse(Item item);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "outlet", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Item toEntity(ItemRequest request);
}
