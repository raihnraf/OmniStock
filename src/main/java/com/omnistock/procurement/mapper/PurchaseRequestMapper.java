package com.omnistock.procurement.mapper;

import com.omnistock.procurement.domain.PurchaseRequest;
import com.omnistock.procurement.domain.PurchaseRequestLineItem;
import com.omnistock.procurement.dto.PurchaseRequestLineItemResponse;
import com.omnistock.procurement.dto.PurchaseRequestResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PurchaseRequestMapper {

    @Mapping(target = "requesterName", ignore = true)
    @Mapping(target = "supplierName", ignore = true)
    @Mapping(target = "lineItemCount", ignore = true)
    PurchaseRequestResponse toResponse(PurchaseRequest purchaseRequest);

    PurchaseRequestLineItemResponse toLineItemResponse(PurchaseRequestLineItem lineItem);
}
