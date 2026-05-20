package com.omnistock.inventory.repository;

import com.omnistock.inventory.domain.ItemParLevel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemParLevelRepository extends JpaRepository<ItemParLevel, UUID> {

    Optional<ItemParLevel> findByItemIdAndOutletId(UUID itemId, UUID outletId);

    List<ItemParLevel> findByOutletId(UUID outletId);

    boolean existsByItemIdAndOutletId(UUID itemId, UUID outletId);
}
