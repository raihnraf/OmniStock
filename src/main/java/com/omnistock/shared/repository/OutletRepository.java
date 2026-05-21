package com.omnistock.shared.repository;

import com.omnistock.shared.domain.Outlet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutletRepository extends JpaRepository<Outlet, UUID> {

    Optional<Outlet> findByCode(String code);

    Optional<Outlet> findByIdAndIsActiveTrue(UUID id);

    List<Outlet> findByIsActiveTrue();

    List<Outlet> findAllByIsActiveTrueOrderByCreatedAtDesc();
}
