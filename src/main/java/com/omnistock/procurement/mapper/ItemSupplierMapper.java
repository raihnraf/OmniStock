package com.omnistock.procurement.mapper;

import com.omnistock.procurement.domain.ItemSupplier;
import com.omnistock.procurement.dto.ItemSupplierRequest;
import com.omnistock.procurement.dto.ItemSupplierResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ItemSupplierMapper {

    ItemSupplierResponse toResponse(ItemSupplier itemSupplier);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    ItemSupplier toEntity(ItemSupplierRequest request);
}
