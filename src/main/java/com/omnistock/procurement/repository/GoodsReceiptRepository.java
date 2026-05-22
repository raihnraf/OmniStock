package com.omnistock.procurement.repository;

import com.omnistock.procurement.domain.GoodsReceipt;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GoodsReceiptRepository extends JpaRepository<GoodsReceipt, UUID> {

    Optional<GoodsReceipt> findByGrNumber(String grNumber);

    List<GoodsReceipt> findByPurchaseOrderId(UUID purchaseOrderId);

    Page<GoodsReceipt> findByOutletIdOrderByCreatedAtDesc(UUID outletId, Pageable pageable);

    @Query("SELECT gr FROM GoodsReceipt gr WHERE gr.outletId = :outletId AND gr.createdAt BETWEEN :start AND :end ORDER BY gr.createdAt DESC")
    List<GoodsReceipt> findByOutletIdAndCreatedAtBetween(@Param("outletId") UUID outletId,
                                                          @Param("start") Instant start,
                                                          @Param("end") Instant end);
}
