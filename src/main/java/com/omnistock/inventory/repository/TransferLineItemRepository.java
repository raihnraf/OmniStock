package com.omnistock.inventory.repository;

import com.omnistock.inventory.domain.TransferLineItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TransferLineItemRepository extends JpaRepository<TransferLineItem, UUID> {

    List<TransferLineItem> findByTransferId(UUID transferId);
}
