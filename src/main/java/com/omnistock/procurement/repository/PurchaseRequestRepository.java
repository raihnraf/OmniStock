package com.omnistock.procurement.repository;

import com.omnistock.procurement.domain.PRStatus;
import com.omnistock.procurement.domain.PurchaseRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, UUID> {

    List<PurchaseRequest> findByOutletIdAndStatusIn(UUID outletId, List<PRStatus> statuses);

    Page<PurchaseRequest> findByStatus(PRStatus status, Pageable pageable);

    Optional<PurchaseRequest> findByPrNumber(String prNumber);

    Page<PurchaseRequest> findByOutletIdOrderByCreatedAtDesc(UUID outletId, Pageable pageable);
}
