package com.omnistock.procurement.mapper;

import com.omnistock.procurement.domain.GoodsReceipt;
import com.omnistock.procurement.domain.GoodsReceiptLineItem;
import com.omnistock.procurement.dto.GoodsReceiptLineItemResponse;
import com.omnistock.procurement.dto.GoodsReceiptResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface GoodsReceiptMapper {

    @Mapping(target = "poNumber", ignore = true)
    @Mapping(target = "lineItemCount", ignore = true)
    GoodsReceiptResponse toResponse(GoodsReceipt goodsReceipt);

    GoodsReceiptLineItemResponse toResponse(GoodsReceiptLineItem lineItem);
}
