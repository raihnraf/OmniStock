package com.omnistock.procurement.repository;

import com.omnistock.procurement.domain.PurchaseRequestLineItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PurchaseRequestLineItemRepository extends JpaRepository<PurchaseRequestLineItem, UUID> {

    List<PurchaseRequestLineItem> findByPurchaseRequestId(UUID purchaseRequestId);
}
