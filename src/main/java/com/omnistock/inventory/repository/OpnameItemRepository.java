package com.omnistock.inventory.repository;

import com.omnistock.inventory.domain.OpnameItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OpnameItemRepository extends JpaRepository<OpnameItem, UUID> {

    List<OpnameItem> findByOpnameSessionIdOrderByVarianceValueAsc(UUID sessionId);

    List<OpnameItem> findByOpnameSessionId(UUID sessionId);

    Optional<OpnameItem> findByOpnameSessionIdAndItemId(UUID sessionId, UUID itemId);

    boolean existsByOpnameSessionIdAndItemId(UUID sessionId, UUID itemId);
}
