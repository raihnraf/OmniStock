package com.omnistock.procurement.service;

import com.omnistock.procurement.domain.GoodsReceipt;
import com.omnistock.procurement.domain.GoodsReceiptLineItem;
import com.omnistock.procurement.domain.POStatus;
import com.omnistock.procurement.domain.POLineItem;
import com.omnistock.procurement.domain.PurchaseOrder;
import com.omnistock.procurement.dto.GoodsReceiptLineItemRequest;
import com.omnistock.procurement.dto.GoodsReceiptLineItemResponse;
import com.omnistock.procurement.dto.GoodsReceiptRequest;
import com.omnistock.procurement.dto.GoodsReceiptResponse;
import com.omnistock.procurement.mapper.GoodsReceiptMapper;
import com.omnistock.procurement.repository.GoodsReceiptLineItemRepository;
import com.omnistock.procurement.repository.GoodsReceiptRepository;
import com.omnistock.procurement.repository.POLineItemRepository;
import com.omnistock.procurement.repository.PurchaseOrderRepository;
import com.omnistock.shared.domain.AuditActionType;
import com.omnistock.shared.domain.AuditRecord;
import com.omnistock.shared.event.GoodsReceivedEvent;
import com.omnistock.shared.repository.AuditRecordRepository;
import com.omnistock.shared.service.BusinessNumberGenerator;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class GoodsReceiptService {

    private final GoodsReceiptRepository goodsReceiptRepository;
    private final GoodsReceiptLineItemRepository goodsReceiptLineItemRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final POLineItemRepository poLineItemRepository;
    private final PurchaseOrderService purchaseOrderService;
    private final SupplierService supplierService;
    private final AuditRecordRepository auditRecordRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final GoodsReceiptMapper goodsReceiptMapper;
    private final BusinessNumberGenerator businessNumberGenerator;

    public GoodsReceiptService(GoodsReceiptRepository goodsReceiptRepository,
                               GoodsReceiptLineItemRepository goodsReceiptLineItemRepository,
                               PurchaseOrderRepository purchaseOrderRepository,
                               POLineItemRepository poLineItemRepository,
                               PurchaseOrderService purchaseOrderService,
                               SupplierService supplierService,
                               AuditRecordRepository auditRecordRepository,
                               ApplicationEventPublisher eventPublisher,
                               GoodsReceiptMapper goodsReceiptMapper,
                               BusinessNumberGenerator businessNumberGenerator) {
        this.goodsReceiptRepository = goodsReceiptRepository;
        this.goodsReceiptLineItemRepository = goodsReceiptLineItemRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.poLineItemRepository = poLineItemRepository;
        this.purchaseOrderService = purchaseOrderService;
        this.supplierService = supplierService;
        this.auditRecordRepository = auditRecordRepository;
        this.eventPublisher = eventPublisher;
        this.goodsReceiptMapper = goodsReceiptMapper;
        this.businessNumberGenerator = businessNumberGenerator;
    }

    @Transactional
    public GoodsReceiptResponse receiveGoods(GoodsReceiptRequest request, String receiverId) {
        // 1. Find PO and validate status
        PurchaseOrder po = purchaseOrderRepository.findById(request.purchaseOrderId())
                .orElseThrow(() -> new IllegalArgumentException("Purchase order not found: " + request.purchaseOrderId()));

        POStatus currentStatus = po.getStatus();
        if (currentStatus != POStatus.ISSUED && currentStatus != POStatus.PARTIALLY_RECEIVED) {
            throw new IllegalStateException("Cannot receive against PO with status: " + currentStatus + ". Must be ISSUED or PARTIALLY_RECEIVED.");
        }

        // 2. Generate GR number
        String grNumber = generateGRNumber();

        // 3. Create GoodsReceipt
        GoodsReceipt gr = GoodsReceipt.create(
                grNumber,
                po.getId(),
                po.getOutletId(),
                UUID.fromString(receiverId != null ? receiverId : "00000000-0000-0000-0000-000000000000"),
                request.notes()
        );
        gr = goodsReceiptRepository.save(gr);

        // 4. Process each line item
        if (request.lineItems() != null) {
            for (GoodsReceiptLineItemRequest lineItemReq : request.lineItems()) {
                // 4a. Find POLineItem and validate it belongs to this PO
                POLineItem poLineItem = poLineItemRepository.findById(lineItemReq.poLineItemId())
                        .orElseThrow(() -> new IllegalArgumentException("PO line item not found: " + lineItemReq.poLineItemId()));

                if (!poLineItem.getPurchaseOrderId().equals(po.getId())) {
                    throw new IllegalArgumentException("PO line item does not belong to the specified PO");
                }

                // 4b. Validate quantity constraints
                BigDecimal remainingQty = poLineItem.getOrderedQuantity().subtract(poLineItem.getReceivedQuantity());
                if (lineItemReq.actualQuantity().compareTo(remainingQty) > 0) {
                    throw new IllegalArgumentException("Cannot receive more than remaining quantity. Ordered: " + poLineItem.getOrderedQuantity() + ", Already received: " + poLineItem.getReceivedQuantity() + ", Remaining: " + remainingQty + ", Trying to receive: " + lineItemReq.actualQuantity());
                }

                // 4c. Create GoodsReceiptLineItem
                GoodsReceiptLineItem grLineItem = GoodsReceiptLineItem.create(
                        gr.getId(),
                        lineItemReq.poLineItemId(),
                        lineItemReq.itemId(),
                        lineItemReq.actualQuantity(),
                        lineItemReq.actualUnitCost()
                );
                goodsReceiptLineItemRepository.save(grLineItem);

                // 4d. Update POLineItem received quantity
                poLineItem.receive(lineItemReq.actualQuantity());
                poLineItemRepository.save(poLineItem);

                // 4e. Publish GoodsReceivedEvent for inventory to create STOCK_IN
                eventPublisher.publishEvent(new GoodsReceivedEvent(
                        lineItemReq.itemId(),
                        po.getOutletId(),
                        lineItemReq.actualQuantity(),
                        lineItemReq.actualUnitCost(),
                        po.getPoNumber(),
                        grNumber,
                        Instant.now()
                ));

                // 4f. Record price change if actual cost differs from agreed price
                if (lineItemReq.actualUnitCost().compareTo(poLineItem.getAgreedUnitPrice()) != 0) {
                    supplierService.recordPriceChange(
                            lineItemReq.itemId(),
                            po.getSupplierId(),
                            lineItemReq.actualUnitCost(),
                            receiverId
                    );
                }
            }
        }

        // 5. Update PO status
        purchaseOrderService.updatePOStatus(po.getId());

        // 6. Audit
        createAudit(AuditActionType.GR_CREATE, "GoodsReceipt", gr.getId());

        // 7. Return response
        return toResponseWithDetails(gr);
    }

    @Transactional(readOnly = true)
    public GoodsReceiptResponse getGoodsReceipt(UUID grId) {
        GoodsReceipt gr = goodsReceiptRepository.findById(grId)
                .orElseThrow(() -> new IllegalArgumentException("Goods receipt not found: " + grId));
        return toResponseWithDetails(gr);
    }

    @Transactional(readOnly = true)
    public List<GoodsReceiptResponse> getGoodsReceiptsByPO(UUID poId) {
        return goodsReceiptRepository.findByPurchaseOrderId(poId).stream()
                .map(this::toResponseWithDetails)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<GoodsReceiptResponse> listGoodsReceiptsByOutlet(UUID outletId, Pageable pageable) {
        return goodsReceiptRepository.findByOutletIdOrderByCreatedAtDesc(outletId, pageable)
                .map(this::toResponseWithDetails);
    }

    @Transactional(readOnly = true)
    public List<GoodsReceiptLineItemResponse> getGoodsReceiptLineItems(UUID grId) {
        return goodsReceiptLineItemRepository.findByGoodsReceiptId(grId).stream()
                .map(goodsReceiptMapper::toResponse)
                .toList();
    }

    private String generateGRNumber() {
        return businessNumberGenerator.generate("GR");
    }

    private GoodsReceiptResponse toResponseWithDetails(GoodsReceipt gr) {
        GoodsReceiptResponse response = goodsReceiptMapper.toResponse(gr);

        // Enrich with PO number
        String poNumber = purchaseOrderRepository.findById(gr.getPurchaseOrderId())
                .map(PurchaseOrder::getPoNumber)
                .orElse(null);

        // Count line items
        int lineItemCount = goodsReceiptLineItemRepository.findByGoodsReceiptId(gr.getId()).size();

        return new GoodsReceiptResponse(
                response.id(),
                response.grNumber(),
                response.purchaseOrderId(),
                poNumber,
                response.outletId(),
                response.receiverId(),
                response.receivedAt(),
                response.notes(),
                response.createdAt(),
                response.updatedAt(),
                lineItemCount
        );
    }

    private void createAudit(AuditActionType actionType, String entityType, UUID entityId) {
        AuditRecord audit = AuditRecord.create(null, actionType, entityType, entityId);
        auditRecordRepository.save(audit);
    }
}
