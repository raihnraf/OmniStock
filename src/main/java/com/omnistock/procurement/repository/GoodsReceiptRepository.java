package com.omnistock.procurement.repository;

import com.omnistock.procurement.domain.GoodsReceipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GoodsReceiptRepository extends JpaRepository<GoodsReceipt, UUID> {

    Optional<GoodsReceipt> findByGrNumber(String grNumber);

    List<GoodsReceipt> findByPurchaseOrderId(UUID purchaseOrderId);

    List<GoodsReceipt> findByOutletIdOrderByCreatedAtDesc(UUID outletId);
}
