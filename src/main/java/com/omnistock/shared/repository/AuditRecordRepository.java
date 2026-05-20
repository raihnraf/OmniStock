package com.omnistock.shared.repository;

import com.omnistock.shared.domain.AuditActionType;
import com.omnistock.shared.domain.AuditRecord;
import com.omnistock.shared.domain.Outlet;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AuditRecordRepository extends JpaRepository<AuditRecord, UUID> {

    List<AuditRecord> findByEntityTypeAndEntityId(String entityType, UUID entityId);

    Page<AuditRecord> findByOutletOrderByTimestampDesc(Outlet outlet, Pageable pageable);

    List<AuditRecord> findByActionType(AuditActionType actionType);
}
