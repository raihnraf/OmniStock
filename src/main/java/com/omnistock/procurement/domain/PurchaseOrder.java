package com.omnistock.procurement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.ParamDef;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "purchase_order")
@EntityListeners(AuditingEntityListener.class)
@FilterDef(name = "procurementOutletScope", parameters = @ParamDef(name = "outletIds", type = java.util.UUID[].class))
@Filter(name = "procurementOutletScope", condition = "outlet_id IN (:outletIds)")
public class PurchaseOrder {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @Column(name = "po_number", nullable = false, unique = true, length = 50)
    private String poNumber;

    @Column(name = "outlet_id", nullable = false)
    private UUID outletId;

    @Column(name = "supplier_id", nullable = false)
    private UUID supplierId;

    @Column(name = "source_purchase_request_id")
    private UUID sourcePurchaseRequestId;

    @Enumerated(jakarta.persistence.EnumType.STRING)
    @Column(nullable = false, length = 30)
    private POStatus status;

    @Column(length = 500)
    private String notes;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "issued_at")
    private Instant issuedAt;

    public PurchaseOrder() {
    }

    private PurchaseOrder(String poNumber, UUID outletId, UUID supplierId,
                          UUID sourcePurchaseRequestId, String notes) {
        this.poNumber = poNumber;
        this.outletId = outletId;
        this.supplierId = supplierId;
        this.sourcePurchaseRequestId = sourcePurchaseRequestId;
        this.status = POStatus.DRAFT;
        this.notes = notes;
    }

    public static PurchaseOrder fromPurchaseRequest(String poNumber, UUID outletId, UUID supplierId,
                                                     UUID sourcePurchaseRequestId, String notes) {
        return new PurchaseOrder(poNumber, outletId, supplierId, sourcePurchaseRequestId, notes);
    }

    public static PurchaseOrder createDirect(String poNumber, UUID outletId, UUID supplierId, String notes) {
        return new PurchaseOrder(poNumber, outletId, supplierId, null, notes);
    }

    public void issue() {
        if (!status.canTransitionTo(POStatus.ISSUED)) {
            throw new IllegalStateException("Cannot issue PO with status: " + status);
        }
        this.status = POStatus.ISSUED;
        this.issuedAt = Instant.now();
    }

    public POStatus computeStatus(List<POLineItem> lineItems) {
        if (lineItems == null || lineItems.isEmpty()) {
            return this.status;
        }

        boolean allFullyReceived = lineItems.stream().allMatch(POLineItem::isFullyReceived);
        boolean anyReceived = lineItems.stream().anyMatch(li -> li.getReceivedQuantity().compareTo(BigDecimal.ZERO) > 0);

        if (allFullyReceived) {
            return POStatus.FULLY_RECEIVED;
        } else if (anyReceived) {
            return POStatus.PARTIALLY_RECEIVED;
        } else {
            return POStatus.ISSUED;
        }
    }

    public UUID getId() {
        return id;
    }

    public String getPoNumber() {
        return poNumber;
    }

    public UUID getOutletId() {
        return outletId;
    }

    public UUID getSupplierId() {
        return supplierId;
    }

    public UUID getSourcePurchaseRequestId() {
        return sourcePurchaseRequestId;
    }

    public POStatus getStatus() {
        return status;
    }

    public void setStatus(POStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PurchaseOrder that = (PurchaseOrder) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
