package com.omnistock.procurement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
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

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "goods_receipt")
@EntityListeners(AuditingEntityListener.class)
@FilterDef(name = "procurementOutletScope", parameters = @ParamDef(name = "outletIds", type = java.util.UUID[].class))
@Filter(name = "procurementOutletScope", condition = "outlet_id IN (:outletIds)")
public class GoodsReceipt {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @Column(name = "gr_number", nullable = false, unique = true, length = 50)
    private String grNumber;

    @Column(name = "purchase_order_id", nullable = false)
    private UUID purchaseOrderId;

    @Column(name = "outlet_id", nullable = false)
    private UUID outletId;

    @Column(name = "receiver_id", nullable = false)
    private UUID receiverId;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(length = 500)
    private String notes;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    public GoodsReceipt() {
    }

    private GoodsReceipt(String grNumber, UUID purchaseOrderId, UUID outletId,
                         UUID receiverId, String notes) {
        this.grNumber = grNumber;
        this.purchaseOrderId = purchaseOrderId;
        this.outletId = outletId;
        this.receiverId = receiverId;
        this.receivedAt = Instant.now();
        this.notes = notes;
    }

    public static GoodsReceipt create(String grNumber, UUID purchaseOrderId, UUID outletId,
                                      UUID receiverId, String notes) {
        return new GoodsReceipt(grNumber, purchaseOrderId, outletId, receiverId, notes);
    }

    public UUID getId() {
        return id;
    }

    public String getGrNumber() {
        return grNumber;
    }

    public UUID getPurchaseOrderId() {
        return purchaseOrderId;
    }

    public UUID getOutletId() {
        return outletId;
    }

    public UUID getReceiverId() {
        return receiverId;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GoodsReceipt that = (GoodsReceipt) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
