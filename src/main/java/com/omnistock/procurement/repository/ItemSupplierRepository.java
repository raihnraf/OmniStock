package com.omnistock.procurement.repository;

import com.omnistock.procurement.domain.ItemSupplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemSupplierRepository extends JpaRepository<ItemSupplier, UUID> {

    List<ItemSupplier> findByItemIdAndActiveTrue(UUID itemId);

    List<ItemSupplier> findBySupplierIdAndActiveTrue(UUID supplierId);

    Optional<ItemSupplier> findByItemIdAndSupplierIdAndActiveTrue(UUID itemId, UUID supplierId);
}
