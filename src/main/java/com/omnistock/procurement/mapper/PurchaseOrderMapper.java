package com.omnistock.procurement.mapper;

import com.omnistock.procurement.domain.POLineItem;
import com.omnistock.procurement.domain.PurchaseOrder;
import com.omnistock.procurement.dto.POLineItemResponse;
import com.omnistock.procurement.dto.PurchaseOrderResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PurchaseOrderMapper {

    @Mapping(target = "supplierName", ignore = true)
    @Mapping(target = "prNumber", ignore = true)
    @Mapping(target = "lineItemCount", ignore = true)
    @Mapping(target = "totalOrderedValue", ignore = true)
    PurchaseOrderResponse toResponse(PurchaseOrder purchaseOrder);

    @Mapping(target = "isFullyReceived", ignore = true)
    POLineItemResponse toResponse(POLineItem poLineItem);
}
