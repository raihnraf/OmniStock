package com.omnistock.procurement.repository;

import com.omnistock.procurement.domain.SupplierPriceHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SupplierPriceHistoryRepository extends JpaRepository<SupplierPriceHistory, UUID> {

    List<SupplierPriceHistory> findByItemIdAndSupplierIdOrderByEffectiveDateDesc(UUID itemId, UUID supplierId);
}
