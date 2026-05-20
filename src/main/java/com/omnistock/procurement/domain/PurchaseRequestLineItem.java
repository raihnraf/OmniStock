package com.omnistock.procurement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.GenericGenerator;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "purchase_request_line_item")
@EntityListeners(AuditingEntityListener.class)
public class PurchaseRequestLineItem {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @Column(name = "purchase_request_id", nullable = false)
    private UUID purchaseRequestId;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "requested_quantity", nullable = false, precision = 12, scale = 2)
    private BigDecimal requestedQuantity;

    @Column(name = "estimated_price", precision = 12, scale = 2)
    private BigDecimal estimatedPrice;

    @Column(name = "purchase_unit", nullable = false, length = 50)
    private String purchaseUnit;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    public PurchaseRequestLineItem() {
    }

    private PurchaseRequestLineItem(UUID purchaseRequestId, UUID itemId,
                                    BigDecimal requestedQuantity, BigDecimal estimatedPrice,
                                    String purchaseUnit) {
        this.purchaseRequestId = purchaseRequestId;
        this.itemId = itemId;
        this.requestedQuantity = requestedQuantity;
        this.estimatedPrice = estimatedPrice;
        this.purchaseUnit = purchaseUnit;
    }

    public static PurchaseRequestLineItem create(UUID purchaseRequestId, UUID itemId,
                                                 BigDecimal requestedQuantity, BigDecimal estimatedPrice,
                                                 String purchaseUnit) {
        return new PurchaseRequestLineItem(purchaseRequestId, itemId, requestedQuantity, estimatedPrice, purchaseUnit);
    }

    public UUID getId() {
        return id;
    }

    public UUID getPurchaseRequestId() {
        return purchaseRequestId;
    }

    public UUID getItemId() {
        return itemId;
    }

    public BigDecimal getRequestedQuantity() {
        return requestedQuantity;
    }

    public BigDecimal getEstimatedPrice() {
        return estimatedPrice;
    }

    public String getPurchaseUnit() {
        return purchaseUnit;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PurchaseRequestLineItem that = (PurchaseRequestLineItem) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
