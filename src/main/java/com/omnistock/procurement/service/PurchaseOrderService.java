package com.omnistock.procurement.service;

import com.omnistock.procurement.domain.POStatus;
import com.omnistock.procurement.domain.POLineItem;
import com.omnistock.procurement.domain.PRStatus;
import com.omnistock.procurement.domain.PurchaseOrder;
import com.omnistock.procurement.domain.PurchaseRequest;
import com.omnistock.procurement.domain.PurchaseRequestLineItem;
import com.omnistock.procurement.dto.POLineItemRequest;
import com.omnistock.procurement.dto.POLineItemResponse;
import com.omnistock.procurement.dto.PurchaseOrderRequest;
import com.omnistock.procurement.dto.PurchaseOrderResponse;
import com.omnistock.procurement.mapper.PurchaseOrderMapper;
import com.omnistock.procurement.repository.ItemSupplierRepository;
import com.omnistock.procurement.repository.POLineItemRepository;
import com.omnistock.procurement.repository.PurchaseOrderRepository;
import com.omnistock.procurement.repository.PurchaseRequestLineItemRepository;
import com.omnistock.procurement.repository.PurchaseRequestRepository;
import com.omnistock.procurement.repository.SupplierRepository;
import com.omnistock.shared.domain.AuditActionType;
import com.omnistock.shared.domain.AuditRecord;
import com.omnistock.shared.repository.AuditRecordRepository;
import com.omnistock.shared.service.BusinessNumberGenerator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final POLineItemRepository poLineItemRepository;
    private final PurchaseRequestRepository purchaseRequestRepository;
    private final PurchaseRequestLineItemRepository purchaseRequestLineItemRepository;
    private final SupplierRepository supplierRepository;
    private final ItemSupplierRepository itemSupplierRepository;
    private final AuditRecordRepository auditRecordRepository;
    private final PurchaseOrderMapper purchaseOrderMapper;
    private final BusinessNumberGenerator businessNumberGenerator;

    public PurchaseOrderService(PurchaseOrderRepository purchaseOrderRepository,
                                POLineItemRepository poLineItemRepository,
                                PurchaseRequestRepository purchaseRequestRepository,
                                PurchaseRequestLineItemRepository purchaseRequestLineItemRepository,
                                SupplierRepository supplierRepository,
                                ItemSupplierRepository itemSupplierRepository,
                                AuditRecordRepository auditRecordRepository,
                                PurchaseOrderMapper purchaseOrderMapper,
                                BusinessNumberGenerator businessNumberGenerator) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.poLineItemRepository = poLineItemRepository;
        this.purchaseRequestRepository = purchaseRequestRepository;
        this.purchaseRequestLineItemRepository = purchaseRequestLineItemRepository;
        this.supplierRepository = supplierRepository;
        this.itemSupplierRepository = itemSupplierRepository;
        this.auditRecordRepository = auditRecordRepository;
        this.purchaseOrderMapper = purchaseOrderMapper;
        this.businessNumberGenerator = businessNumberGenerator;
    }

    @Transactional
    public PurchaseOrderResponse createPOFromPR(UUID prId) {
        PurchaseRequest pr = purchaseRequestRepository.findById(prId)
                .orElseThrow(() -> new IllegalArgumentException("Purchase request not found: " + prId));

        if (pr.getStatus() != PRStatus.APPROVED) {
            throw new IllegalStateException("Can only create PO from APPROVED PRs. Current status: " + pr.getStatus());
        }

        // Check no existing PO for this PR
        purchaseOrderRepository.findBySourcePurchaseRequestId(prId)
                .ifPresent(existing -> {
                    throw new IllegalStateException("PO already exists for PR: " + pr.getPrNumber());
                });

        String poNumber = generatePONumber();

        PurchaseOrder po = PurchaseOrder.fromPurchaseRequest(
                poNumber,
                pr.getOutletId(),
                pr.getPreferredSupplierId(),
                prId,
                pr.getNotes()
        );
        po = purchaseOrderRepository.save(po);

        // Copy PR line items to PO line items
        List<PurchaseRequestLineItem> prLineItems = purchaseRequestLineItemRepository.findByPurchaseRequestId(prId);
        for (PurchaseRequestLineItem prLineItem : prLineItems) {
            // Look up ItemSupplier for current supplier price
            BigDecimal agreedUnitPrice = itemSupplierRepository
                    .findByItemIdAndSupplierIdAndActiveTrue(prLineItem.getItemId(), pr.getPreferredSupplierId())
                    .map(itemSupplier -> itemSupplier.getPrice())
                    .orElse(prLineItem.getEstimatedPrice());

            POLineItem poLineItem = POLineItem.create(
                    po.getId(),
                    prLineItem.getItemId(),
                    prLineItem.getRequestedQuantity(),
                    agreedUnitPrice,
                    prLineItem.getPurchaseUnit()
            );
            poLineItemRepository.save(poLineItem);
        }

        createAudit(AuditActionType.PO_CREATE, "PurchaseOrder", po.getId());

        return toResponseWithDetails(po);
    }

    @Transactional
    public PurchaseOrderResponse createPODirect(PurchaseOrderRequest request) {
        // Validate supplier exists
        supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new IllegalArgumentException("Supplier not found: " + request.supplierId()));

        String poNumber = generatePONumber();

        PurchaseOrder po = PurchaseOrder.createDirect(
                poNumber,
                request.outletId(),
                request.supplierId(),
                request.notes()
        );
        po = purchaseOrderRepository.save(po);

        // Create line items
        if (request.lineItems() != null) {
            for (POLineItemRequest lineItemReq : request.lineItems()) {
                POLineItem poLineItem = POLineItem.create(
                        po.getId(),
                        lineItemReq.itemId(),
                        lineItemReq.orderedQuantity(),
                        lineItemReq.agreedUnitPrice(),
                        lineItemReq.purchaseUnit()
                );
                poLineItemRepository.save(poLineItem);
            }
        }

        createAudit(AuditActionType.PO_CREATE, "PurchaseOrder", po.getId());

        return toResponseWithDetails(po);
    }

    @Transactional
    public PurchaseOrderResponse issuePO(UUID poId) {
        PurchaseOrder po = purchaseOrderRepository.findById(poId)
                .orElseThrow(() -> new IllegalArgumentException("Purchase order not found: " + poId));

        if (po.getStatus() != POStatus.DRAFT) {
            throw new IllegalStateException("Can only issue DRAFT POs. Current status: " + po.getStatus());
        }

        po.issue();
        po = purchaseOrderRepository.save(po);

        createAudit(AuditActionType.PO_ISSUE, "PurchaseOrder", po.getId());

        return toResponseWithDetails(po);
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse getPurchaseOrder(UUID poId) {
        PurchaseOrder po = purchaseOrderRepository.findById(poId)
                .orElseThrow(() -> new IllegalArgumentException("Purchase order not found: " + poId));
        return toResponseWithDetails(po);
    }

    @Transactional(readOnly = true)
    public Page<PurchaseOrderResponse> listPurchaseOrdersByOutlet(UUID outletId, Pageable pageable) {
        return purchaseOrderRepository.findByOutletIdOrderByCreatedAtDesc(outletId, pageable)
                .map(this::toResponseWithDetails);
    }

    @Transactional(readOnly = true)
    public Page<PurchaseOrderResponse> listPurchaseOrdersBySupplier(UUID supplierId, Pageable pageable) {
        return purchaseOrderRepository.findBySupplierIdAndStatusIn(supplierId, List.of(
                        POStatus.DRAFT, POStatus.ISSUED, POStatus.PARTIALLY_RECEIVED, POStatus.FULLY_RECEIVED),
                pageable)
                .map(this::toResponseWithDetails);
    }

    @Transactional(readOnly = true)
    public List<POLineItemResponse> getPOLineItems(UUID poId) {
        return poLineItemRepository.findByPurchaseOrderId(poId).stream()
                .map(li -> {
                    POLineItemResponse response = purchaseOrderMapper.toResponse(li);
                    return new POLineItemResponse(
                            response.id(),
                            response.purchaseOrderId(),
                            response.itemId(),
                            response.orderedQuantity(),
                            response.receivedQuantity(),
                            response.agreedUnitPrice(),
                            response.purchaseUnit(),
                            li.isFullyReceived()
                    );
                })
                .toList();
    }

    @Transactional
    public POStatus updatePOStatus(UUID poId) {
        PurchaseOrder po = purchaseOrderRepository.findById(poId)
                .orElseThrow(() -> new IllegalArgumentException("Purchase order not found: " + poId));

        List<POLineItem> lineItems = poLineItemRepository.findByPurchaseOrderId(poId);
        POStatus newStatus = po.computeStatus(lineItems);

        if (newStatus != po.getStatus()) {
            po.setStatus(newStatus);
            purchaseOrderRepository.save(po);
        }

        return po.getStatus();
    }

    private String generatePONumber() {
        return businessNumberGenerator.generate("PO");
    }

    private PurchaseOrderResponse toResponseWithDetails(PurchaseOrder po) {
        PurchaseOrderResponse response = purchaseOrderMapper.toResponse(po);

        // Enrich with supplier name
        String supplierName = supplierRepository.findById(po.getSupplierId())
                .map(s -> s.getName())
                .orElse(null);

        // Enrich with PR number if applicable
        String prNumber = null;
        if (po.getSourcePurchaseRequestId() != null) {
            prNumber = purchaseRequestRepository.findById(po.getSourcePurchaseRequestId())
                    .map(PurchaseRequest::getPrNumber)
                    .orElse(null);
        }

        // Count line items and compute total ordered value
        List<POLineItem> lineItems = poLineItemRepository.findByPurchaseOrderId(po.getId());
        int lineItemCount = lineItems.size();
        BigDecimal totalOrderedValue = lineItems.stream()
                .map(li -> li.getOrderedQuantity().multiply(li.getAgreedUnitPrice()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new PurchaseOrderResponse(
                response.id(),
                response.poNumber(),
                response.outletId(),
                response.supplierId(),
                supplierName,
                response.sourcePurchaseRequestId(),
                prNumber,
                response.status(),
                response.notes(),
                response.createdAt(),
                response.updatedAt(),
                response.issuedAt(),
                lineItemCount,
                totalOrderedValue
        );
    }

    private void createAudit(AuditActionType actionType, String entityType, UUID entityId) {
        AuditRecord audit = AuditRecord.create(null, actionType, entityType, entityId);
        auditRecordRepository.save(audit);
    }
}
