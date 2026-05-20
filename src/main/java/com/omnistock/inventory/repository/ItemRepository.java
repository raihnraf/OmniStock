package com.omnistock.inventory.repository;

import com.omnistock.inventory.domain.Item;
import com.omnistock.inventory.domain.ItemCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemRepository extends JpaRepository<Item, UUID> {

    List<Item> findByIsActiveTrueOrderByCreatedAtDesc();

    Optional<Item> findByOutletIdAndCodeAndIsActiveTrue(UUID outletId, String code);

    List<Item> findByOutletIdAndIsActiveTrue(UUID outletId);

    List<Item> findByCategoryIdAndIsActiveTrue(ItemCategory category);
}
