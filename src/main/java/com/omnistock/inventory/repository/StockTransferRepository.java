package com.omnistock.inventory.repository;

import com.omnistock.inventory.domain.StockTransfer;
import com.omnistock.inventory.domain.TransferStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockTransferRepository extends JpaRepository<StockTransfer, UUID> {

    List<StockTransfer> findBySourceOutletIdOrderByCreatedAtDesc(UUID sourceOutletId, Pageable pageable);

    List<StockTransfer> findByDestinationOutletIdOrderByCreatedAtDesc(UUID destinationOutletId, Pageable pageable);

    List<StockTransfer> findByStatus(TransferStatus status);

    Optional<StockTransfer> findByTransferNumber(String transferNumber);

    List<StockTransfer> findBySourceOutletIdAndStatusOrderByCreatedAtDesc(UUID sourceOutletId, TransferStatus status, Pageable pageable);

    List<StockTransfer> findByDestinationOutletIdAndStatusOrderByCreatedAtDesc(UUID destinationOutletId, TransferStatus status, Pageable pageable);
}
