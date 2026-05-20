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
@Table(name = "supplier_price_history")
@EntityListeners(AuditingEntityListener.class)
public class SupplierPriceHistory {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "supplier_id", nullable = false)
    private UUID supplierId;

    @Column(name = "previous_price", precision = 12, scale = 2)
    private BigDecimal previousPrice;

    @Column(name = "new_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal newPrice;

    @Column(name = "effective_date", nullable = false)
    private Instant effectiveDate;

    @Column(name = "changed_by", length = 100)
    private String changedBy;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    public SupplierPriceHistory() {
    }

    private SupplierPriceHistory(UUID itemId, UUID supplierId, BigDecimal previousPrice,
                                 BigDecimal newPrice, String changedBy) {
        this.itemId = itemId;
        this.supplierId = supplierId;
        this.previousPrice = previousPrice;
        this.newPrice = newPrice;
        this.changedBy = changedBy;
        this.effectiveDate = Instant.now();
    }

    public static SupplierPriceHistory create(UUID itemId, UUID supplierId, BigDecimal previousPrice,
                                              BigDecimal newPrice, String changedBy) {
        return new SupplierPriceHistory(itemId, supplierId, previousPrice, newPrice, changedBy);
    }

    public UUID getId() {
        return id;
    }

    public UUID getItemId() {
        return itemId;
    }

    public UUID getSupplierId() {
        return supplierId;
    }

    public BigDecimal getPreviousPrice() {
        return previousPrice;
    }

    public BigDecimal getNewPrice() {
        return newPrice;
    }

    public Instant getEffectiveDate() {
        return effectiveDate;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SupplierPriceHistory that = (SupplierPriceHistory) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
