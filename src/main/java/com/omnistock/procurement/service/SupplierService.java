package com.omnistock.procurement.service;

import com.omnistock.procurement.domain.ItemSupplier;
import com.omnistock.procurement.domain.Supplier;
import com.omnistock.procurement.domain.SupplierPriceHistory;
import com.omnistock.procurement.dto.ItemSupplierRequest;
import com.omnistock.procurement.dto.ItemSupplierResponse;
import com.omnistock.procurement.dto.PriceHistoryResponse;
import com.omnistock.procurement.dto.SupplierRequest;
import com.omnistock.procurement.dto.SupplierResponse;
import com.omnistock.procurement.mapper.ItemSupplierMapper;
import com.omnistock.procurement.mapper.SupplierMapper;
import com.omnistock.procurement.repository.ItemSupplierRepository;
import com.omnistock.procurement.repository.SupplierPriceHistoryRepository;
import com.omnistock.procurement.repository.SupplierRepository;
import com.omnistock.shared.domain.AuditActionType;
import com.omnistock.shared.domain.AuditRecord;
import com.omnistock.shared.repository.AuditRecordRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final ItemSupplierRepository itemSupplierRepository;
    private final SupplierPriceHistoryRepository supplierPriceHistoryRepository;
    private final AuditRecordRepository auditRecordRepository;
    private final SupplierMapper supplierMapper;
    private final ItemSupplierMapper itemSupplierMapper;

    public SupplierService(SupplierRepository supplierRepository,
                           ItemSupplierRepository itemSupplierRepository,
                           SupplierPriceHistoryRepository supplierPriceHistoryRepository,
                           AuditRecordRepository auditRecordRepository,
                           SupplierMapper supplierMapper,
                           ItemSupplierMapper itemSupplierMapper) {
        this.supplierRepository = supplierRepository;
        this.itemSupplierRepository = itemSupplierRepository;
        this.supplierPriceHistoryRepository = supplierPriceHistoryRepository;
        this.auditRecordRepository = auditRecordRepository;
        this.supplierMapper = supplierMapper;
        this.itemSupplierMapper = itemSupplierMapper;
    }

    @Transactional
    public SupplierResponse createSupplier(SupplierRequest request) {
        // Validate code uniqueness
        supplierRepository.findByCodeAndActiveTrue(request.code())
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("Supplier code already exists: " + request.code());
                });

        Supplier supplier = Supplier.create(
                request.code(),
                request.name(),
                request.contactPerson(),
                request.email(),
                request.phone(),
                request.address(),
                request.leadTimeDays(),
                request.paymentTerms()
        );
        supplier = supplierRepository.save(supplier);

        createAudit(AuditActionType.CREATE, "Supplier", supplier.getId());

        return supplierMapper.toResponse(supplier);
    }

    @Transactional
    public SupplierResponse updateSupplier(UUID id, SupplierRequest request) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Supplier not found: " + id));

        supplier.setName(request.name());
        supplier.setCode(request.code());
        supplier.setContactPerson(request.contactPerson());
        supplier.setEmail(request.email());
        supplier.setPhone(request.phone());
        supplier.setAddress(request.address());
        supplier.setLeadTimeDays(request.leadTimeDays());
        supplier.setPaymentTerms(request.paymentTerms());
        supplier = supplierRepository.save(supplier);

        createAudit(AuditActionType.UPDATE, "Supplier", supplier.getId());

        return supplierMapper.toResponse(supplier);
    }

    @Transactional
    public void deactivateSupplier(UUID id) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Supplier not found: " + id));

        supplier.setActive(false);
        supplierRepository.save(supplier);

        createAudit(AuditActionType.DELETE, "Supplier", supplier.getId());
    }

    @Transactional(readOnly = true)
    public Page<SupplierResponse> listActiveSuppliers(Pageable pageable) {
        return supplierRepository.findByActiveTrueOrderByCreatedAtDesc(pageable)
                .map(supplierMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public SupplierResponse getSupplier(UUID id) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Supplier not found: " + id));
        return supplierMapper.toResponse(supplier);
    }

    @Transactional
    public ItemSupplierResponse mapItemToSupplier(ItemSupplierRequest request) {
        // Validate supplier exists
        supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new IllegalArgumentException("Supplier not found: " + request.supplierId()));

        // Validate item-supplier pair doesn't already exist
        itemSupplierRepository.findByItemIdAndSupplierIdAndActiveTrue(request.itemId(), request.supplierId())
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("Item-supplier mapping already exists for item " + request.itemId() + " and supplier " + request.supplierId());
                });

        ItemSupplier itemSupplier = ItemSupplier.create(
                request.itemId(),
                request.supplierId(),
                request.price(),
                request.purchaseUnit()
        );
        itemSupplier = itemSupplierRepository.save(itemSupplier);

        createAudit(AuditActionType.CREATE, "ItemSupplier", itemSupplier.getId());

        return itemSupplierMapper.toResponse(itemSupplier);
    }

    @Transactional
    public void removeItemSupplierMapping(UUID id) {
        ItemSupplier itemSupplier = itemSupplierRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Item-supplier mapping not found: " + id));

        itemSupplier.setActive(false);
        itemSupplierRepository.save(itemSupplier);
    }

    @Transactional(readOnly = true)
    public List<ItemSupplierResponse> getItemSuppliers(UUID itemId) {
        return itemSupplierRepository.findByItemIdAndActiveTrue(itemId).stream()
                .map(itemSupplierMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ItemSupplierResponse> getSupplierItems(UUID supplierId) {
        return itemSupplierRepository.findBySupplierIdAndActiveTrue(supplierId).stream()
                .map(itemSupplierMapper::toResponse)
                .toList();
    }

    @Transactional
    public void recordPriceChange(UUID itemId, UUID supplierId, BigDecimal newPrice, String changedBy) {
        ItemSupplier itemSupplier = itemSupplierRepository.findByItemIdAndSupplierIdAndActiveTrue(itemId, supplierId)
                .orElseThrow(() -> new IllegalArgumentException("Item-supplier mapping not found for item " + itemId + " and supplier " + supplierId));

        BigDecimal previousPrice = itemSupplier.getPrice();

        // Only record if price actually changed
        if (previousPrice.compareTo(newPrice) != 0) {
            SupplierPriceHistory history = SupplierPriceHistory.create(
                    itemId,
                    supplierId,
                    previousPrice,
                    newPrice,
                    changedBy
            );
            supplierPriceHistoryRepository.save(history);

            // Update the current price
            itemSupplier.setPrice(newPrice);
            itemSupplierRepository.save(itemSupplier);
        }
    }

    @Transactional(readOnly = true)
    public List<PriceHistoryResponse> getPriceHistory(UUID itemId, UUID supplierId) {
        return supplierPriceHistoryRepository.findByItemIdAndSupplierIdOrderByEffectiveDateDesc(itemId, supplierId)
                .stream()
                .map(history -> new PriceHistoryResponse(
                        history.getId(),
                        history.getItemId(),
                        history.getSupplierId(),
                        history.getPreviousPrice(),
                        history.getNewPrice(),
                        history.getEffectiveDate(),
                        history.getChangedBy(),
                        history.getCreatedAt()
                ))
                .toList();
    }

    private void createAudit(AuditActionType actionType, String entityType, UUID entityId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        AuditRecord audit = AuditRecord.create(null, actionType, entityType, entityId);
        auditRecordRepository.save(audit);
    }
}
