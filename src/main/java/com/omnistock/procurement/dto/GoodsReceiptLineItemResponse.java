package com.omnistock.procurement.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record GoodsReceiptLineItemResponse(
    UUID id,
    UUID goodsReceiptId,
    UUID poLineItemId,
    UUID itemId,
    BigDecimal actualQuantity,
    BigDecimal actualUnitCost
) {
}
