package com.omnistock.procurement.repository;

import com.omnistock.procurement.domain.GoodsReceiptLineItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GoodsReceiptLineItemRepository extends JpaRepository<GoodsReceiptLineItem, UUID> {

    List<GoodsReceiptLineItem> findByGoodsReceiptId(UUID goodsReceiptId);
}
