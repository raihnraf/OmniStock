package com.omnistock.procurement.repository;

import com.omnistock.procurement.domain.PRStatus;
import com.omnistock.procurement.domain.PurchaseRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, UUID> {

    List<PurchaseRequest> findByOutletIdAndStatusIn(UUID outletId, List<PRStatus> statuses);

    List<PurchaseRequest> findByStatus(PRStatus status);

    Optional<PurchaseRequest> findByPrNumber(String prNumber);

    List<PurchaseRequest> findByOutletIdOrderByCreatedAtDesc(UUID outletId);
}
