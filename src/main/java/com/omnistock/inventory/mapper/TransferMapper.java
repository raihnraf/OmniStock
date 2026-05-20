package com.omnistock.inventory.mapper;

import com.omnistock.inventory.domain.StockTransfer;
import com.omnistock.inventory.domain.TransferLineItem;
import com.omnistock.inventory.dto.TransferLineItemResponse;
import com.omnistock.inventory.dto.TransferResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TransferMapper {

    @Mapping(target = "sourceOutletName", source = "transfer.sourceOutlet.name")
    @Mapping(target = "destinationOutletName", source = "transfer.destinationOutlet.name")
    @Mapping(target = "lineItemCount", ignore = true)
    @Mapping(target = "totalQuantity", ignore = true)
    TransferResponse toResponse(StockTransfer transfer);

    @Mapping(target = "itemName", source = "lineItem.item.name")
    @Mapping(target = "itemCode", source = "lineItem.item.code")
    @Mapping(target = "baseUnit", source = "lineItem.item.baseUnit")
    TransferLineItemResponse toResponse(TransferLineItem lineItem);
}
