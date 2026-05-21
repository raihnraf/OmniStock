package com.omnistock.inventory.repository;

import com.omnistock.inventory.domain.OpnameItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OpnameItemRepository extends JpaRepository<OpnameItem, UUID> {

    List<OpnameItem> findBySessionOrderByVarianceValueAsc(UUID sessionId);

    List<OpnameItem> findBySession(UUID sessionId);

    Optional<OpnameItem> findBySessionAndItem(UUID sessionId, UUID itemId);

    boolean existsBySessionAndItem(UUID sessionId, UUID itemId);
}
