package com.omnistock.inventory.mapper;

import com.omnistock.inventory.domain.OpnameItem;
import com.omnistock.inventory.domain.OpnameSession;
import com.omnistock.inventory.dto.OpnameItemResponse;
import com.omnistock.inventory.dto.OpnameSessionResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OpnameMapper {

    @Mapping(target = "outletId", source = "session.outlet.id")
    @Mapping(target = "outletName", source = "session.outlet.name")
    @Mapping(target = "itemCount", ignore = true)
    OpnameSessionResponse toResponse(OpnameSession session);

    @Mapping(target = "itemId", source = "opnameItem.item.id")
    @Mapping(target = "itemName", source = "opnameItem.item.name")
    @Mapping(target = "itemCode", source = "opnameItem.item.code")
    @Mapping(target = "baseUnit", source = "opnameItem.item.baseUnit")
    OpnameItemResponse toResponse(OpnameItem opnameItem);
}
