package com.omnistock.procurement.repository;

import com.omnistock.procurement.domain.POStatus;
import com.omnistock.procurement.domain.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {

    Optional<PurchaseOrder> findByPoNumber(String poNumber);

    List<PurchaseOrder> findBySupplierIdAndStatusIn(UUID supplierId, List<POStatus> statuses);

    List<PurchaseOrder> findByOutletIdOrderByCreatedAtDesc(UUID outletId);

    Optional<PurchaseOrder> findBySourcePurchaseRequestId(UUID sourcePurchaseRequestId);
}
