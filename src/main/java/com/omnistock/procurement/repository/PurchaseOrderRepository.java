package com.omnistock.procurement.repository;

import com.omnistock.procurement.domain.POStatus;
import com.omnistock.procurement.domain.PurchaseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {

    Optional<PurchaseOrder> findByPoNumber(String poNumber);

    Page<PurchaseOrder> findBySupplierIdAndStatusIn(UUID supplierId, List<POStatus> statuses, Pageable pageable);

    Page<PurchaseOrder> findByOutletIdOrderByCreatedAtDesc(UUID outletId, Pageable pageable);

    Optional<PurchaseOrder> findBySourcePurchaseRequestId(UUID sourcePurchaseRequestId);
}
