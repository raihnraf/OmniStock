package com.omnistock.inventory.repository;

import com.omnistock.inventory.domain.MovementType;
import com.omnistock.inventory.domain.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {

    @Query("SELECT COALESCE(SUM(sm.quantity), 0) FROM StockMovement sm WHERE sm.item.id = :itemId AND sm.outlet.id = :outletId")
    BigDecimal sumQuantityByItemIdAndOutletId(@Param("itemId") UUID itemId, @Param("outletId") UUID outletId);

    Page<StockMovement> findByItemIdAndOutletIdOrderByCreatedAtDesc(UUID itemId, UUID outletId, Pageable pageable);

    Page<StockMovement> findByOutletIdOrderByCreatedAtDesc(UUID outletId, Pageable pageable);

    List<StockMovement> findByReferenceId(UUID referenceId);

    @Query("SELECT sm FROM StockMovement sm WHERE sm.item.id = :itemId AND sm.outlet.id = :outletId AND sm.movementType = :movementType ORDER BY sm.createdAt DESC")
    List<StockMovement> findByItemIdAndOutletIdAndMovementTypeOrderByCreatedAtDesc(
        @Param("itemId") UUID itemId,
        @Param("outletId") UUID outletId,
        @Param("movementType") MovementType movementType);

    @Query("SELECT COALESCE(SUM(sm.quantity), 0) FROM StockMovement sm WHERE sm.item.id = :itemId AND sm.outlet.id = :outletId AND sm.createdAt < :cutoff")
    BigDecimal sumQuantityByItemIdAndOutletIdBeforeDate(@Param("itemId") UUID itemId, @Param("outletId") UUID outletId, @Param("cutoff") Instant cutoff);
}
