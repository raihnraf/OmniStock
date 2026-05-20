package com.omnistock.shared.service;

import com.omnistock.shared.domain.AuditActionType;
import com.omnistock.shared.domain.AuditRecord;
import com.omnistock.shared.domain.Outlet;
import com.omnistock.shared.dto.OutletRequest;
import com.omnistock.shared.dto.OutletResponse;
import com.omnistock.shared.exception.OutletNotFoundException;
import com.omnistock.shared.mapper.OutletMapper;
import com.omnistock.shared.repository.AuditRecordRepository;
import com.omnistock.shared.repository.OutletRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class OutletService {

    private final OutletRepository outletRepository;
    private final AuditRecordRepository auditRecordRepository;
    private final OutletMapper outletMapper;

    public OutletService(OutletRepository outletRepository,
                         AuditRecordRepository auditRecordRepository,
                         OutletMapper outletMapper) {
        this.outletRepository = outletRepository;
        this.auditRecordRepository = auditRecordRepository;
        this.outletMapper = outletMapper;
    }

    @Transactional
    public OutletResponse createOutlet(OutletRequest request) {
        Outlet outlet = new Outlet(request.type(), request.name(), request.code());
        outlet.setAddress(request.address());
        outletRepository.save(outlet);

        createAudit(AuditActionType.CREATE, "Outlet", outlet.getId());

        return outletMapper.toResponse(outlet);
    }

    @Transactional
    public OutletResponse updateOutlet(UUID id, OutletRequest request) {
        Outlet outlet = getOutletById(id);
        outlet.setName(request.name());
        outlet.setType(request.type());
        outlet.setCode(request.code());
        outlet.setAddress(request.address());
        outletRepository.save(outlet);

        createAudit(AuditActionType.UPDATE, "Outlet", id);

        return outletMapper.toResponse(outlet);
    }

    @Transactional
    public void deactivateOutlet(UUID id) {
        Outlet outlet = getOutletById(id);
        outlet.setActive(false);
        outletRepository.save(outlet);

        createAudit(AuditActionType.DELETE, "Outlet", id);
    }

    @Transactional(readOnly = true)
    public List<OutletResponse> listActiveOutlets() {
        return outletMapper.toResponseList(outletRepository.findByIsActiveTrue());
    }

    @Transactional(readOnly = true)
    public OutletResponse getOutlet(UUID id) {
        return outletMapper.toResponse(getOutletById(id));
    }

    private Outlet getOutletById(UUID id) {
        return outletRepository.findById(id)
                .orElseThrow(() -> new OutletNotFoundException(id));
    }

    private void createAudit(AuditActionType actionType, String entityType, UUID entityId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        AuditRecord audit = AuditRecord.create(null, actionType, entityType, entityId);
        auditRecordRepository.save(audit);
    }
}
