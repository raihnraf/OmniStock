package com.omnistock.inventory.repository;

import com.omnistock.inventory.domain.OpnameSession;
import com.omnistock.inventory.domain.OpnameStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OpnameSessionRepository extends JpaRepository<OpnameSession, UUID> {

    List<OpnameSession> findByOutletIdAndStatusOrderByCreatedAtDesc(UUID outletId, OpnameStatus status);

    Page<OpnameSession> findByOutletIdOrderByCreatedAtDesc(UUID outletId, Pageable pageable);

    Optional<OpnameSession> findByIdAndOutletId(UUID id, UUID outletId);
}
