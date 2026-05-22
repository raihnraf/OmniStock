package com.omnistock.inventory.repository;

import com.omnistock.inventory.domain.StockTransfer;
import com.omnistock.inventory.domain.TransferStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockTransferRepository extends JpaRepository<StockTransfer, UUID> {

    Page<StockTransfer> findBySourceOutletIdOrderByCreatedAtDesc(UUID sourceOutletId, Pageable pageable);

    Page<StockTransfer> findByDestinationOutletIdOrderByCreatedAtDesc(UUID destinationOutletId, Pageable pageable);

    List<StockTransfer> findByStatus(TransferStatus status);

    Optional<StockTransfer> findByTransferNumber(String transferNumber);

    Page<StockTransfer> findBySourceOutletIdAndStatusOrderByCreatedAtDesc(UUID sourceOutletId, TransferStatus status, Pageable pageable);

    Page<StockTransfer> findByDestinationOutletIdAndStatusOrderByCreatedAtDesc(UUID destinationOutletId, TransferStatus status, Pageable pageable);
}
