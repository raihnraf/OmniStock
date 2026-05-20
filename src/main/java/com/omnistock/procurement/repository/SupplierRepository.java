package com.omnistock.procurement.repository;

import com.omnistock.procurement.domain.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

    Optional<Supplier> findByCodeAndActiveTrue(String code);

    List<Supplier> findByActiveTrueOrderByCreatedAtDesc();
}
