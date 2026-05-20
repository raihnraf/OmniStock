package com.omnistock.procurement.repository;

import com.omnistock.procurement.domain.POLineItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface POLineItemRepository extends JpaRepository<POLineItem, UUID> {

    List<POLineItem> findByPurchaseOrderId(UUID purchaseOrderId);
}
