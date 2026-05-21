package com.omnistock.inventory.repository;

import com.omnistock.inventory.domain.Item;
import com.omnistock.inventory.domain.ItemCategory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemRepository extends JpaRepository<Item, UUID> {

    List<Item> findByIsActiveTrueOrderByCreatedAtDesc();

    Optional<Item> findByOutletIdAndCodeAndIsActiveTrue(UUID outletId, String code);

    List<Item> findByOutletIdAndIsActiveTrue(UUID outletId);

    List<Item> findByCategoryAndIsActiveTrue(ItemCategory category);

    /**
     * Lock the Item row with SELECT FOR UPDATE to prevent concurrent stock movements.
     * Use this when recording stock movements to ensure the balance check is atomic.
     * Uses PESSIMISTIC_WRITE lock which waits for the lock to be released.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Item i WHERE i.id = :itemId")
    Optional<Item> findByIdWithLock(@Param("itemId") UUID itemId);
}
