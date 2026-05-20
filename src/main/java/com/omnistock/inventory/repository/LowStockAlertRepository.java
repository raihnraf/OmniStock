package com.omnistock.inventory.repository;

import com.omnistock.inventory.domain.LowStockAlert;
import com.omnistock.inventory.domain.LowStockAlert.AlertStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LowStockAlertRepository extends JpaRepository<LowStockAlert, UUID> {

    List<LowStockAlert> findByOutletIdAndAlertStatusOrderByCreatedAtDesc(UUID outletId, AlertStatus alertStatus);

    Optional<LowStockAlert> findByItemIdAndOutletIdAndAlertStatus(UUID itemId, UUID outletId, AlertStatus alertStatus);

    long countByOutletIdAndAlertStatus(UUID outletId, AlertStatus alertStatus);
}
