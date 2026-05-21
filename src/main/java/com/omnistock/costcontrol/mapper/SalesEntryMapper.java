package com.omnistock.costcontrol.mapper;

import com.omnistock.costcontrol.domain.SalesEntry;
import com.omnistock.costcontrol.dto.SalesEntryRequest;
import com.omnistock.costcontrol.dto.SalesEntryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface SalesEntryMapper {

    @Mapping(target = "recipeName", ignore = true)
    SalesEntryResponse toResponse(SalesEntry salesEntry);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "outletId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    SalesEntry toEntity(SalesEntryRequest request);
}
