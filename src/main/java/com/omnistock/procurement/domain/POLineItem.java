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
@Table(name = "po_line_item")
@EntityListeners(AuditingEntityListener.class)
public class POLineItem {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @Column(name = "purchase_order_id", nullable = false)
    private UUID purchaseOrderId;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "ordered_quantity", nullable = false, precision = 12, scale = 2)
    private BigDecimal orderedQuantity;

    @Column(name = "received_quantity", nullable = false, precision = 12, scale = 2)
    private BigDecimal receivedQuantity = BigDecimal.ZERO;

    @Column(name = "agreed_unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal agreedUnitPrice;

    @Column(name = "purchase_unit", nullable = false, length = 50)
    private String purchaseUnit;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    public POLineItem() {
    }

    private POLineItem(UUID purchaseOrderId, UUID itemId, BigDecimal orderedQuantity,
                       BigDecimal agreedUnitPrice, String purchaseUnit) {
        this.purchaseOrderId = purchaseOrderId;
        this.itemId = itemId;
        this.orderedQuantity = orderedQuantity;
        this.agreedUnitPrice = agreedUnitPrice;
        this.purchaseUnit = purchaseUnit;
        this.receivedQuantity = BigDecimal.ZERO;
    }

    public static POLineItem create(UUID purchaseOrderId, UUID itemId, BigDecimal orderedQuantity,
                                    BigDecimal agreedUnitPrice, String purchaseUnit) {
        return new POLineItem(purchaseOrderId, itemId, orderedQuantity, agreedUnitPrice, purchaseUnit);
    }

    public void receive(BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Receive quantity must be positive");
        }
        BigDecimal newReceived = this.receivedQuantity.add(quantity);
        if (newReceived.compareTo(this.orderedQuantity) > 0) {
            throw new IllegalArgumentException("Cannot receive more than ordered quantity. Ordered: " + this.orderedQuantity + ", Already received: " + this.receivedQuantity + ", Trying to receive: " + quantity);
        }
        this.receivedQuantity = newReceived;
    }

    public boolean isFullyReceived() {
        return this.receivedQuantity.compareTo(this.orderedQuantity) >= 0;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPurchaseOrderId() {
        return purchaseOrderId;
    }

    public UUID getItemId() {
        return itemId;
    }

    public BigDecimal getOrderedQuantity() {
        return orderedQuantity;
    }

    public BigDecimal getReceivedQuantity() {
        return receivedQuantity;
    }

    public BigDecimal getAgreedUnitPrice() {
        return agreedUnitPrice;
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
        POLineItem that = (POLineItem) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
