package com.omnistock.inventory.domain;

import com.omnistock.shared.domain.Outlet;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "low_stock_alerts")
@EntityListeners(AuditingEntityListener.class)
public class LowStockAlert {

    @Id
    @jakarta.persistence.GeneratedValue(generator = "UUID")
    @org.hibernate.annotations.GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "outlet_id", nullable = false)
    private Outlet outlet;

    @Column(name = "current_balance", nullable = false, precision = 12, scale = 4)
    private BigDecimal currentBalance;

    @Column(name = "min_level", nullable = false, precision = 12, scale = 4)
    private BigDecimal minLevel;

    @Column(name = "suggested_reorder_qty", precision = 12, scale = 4)
    private BigDecimal suggestedReorderQty;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_status", nullable = false, length = 20)
    private AlertStatus alertStatus = AlertStatus.ACTIVE;

    @CreatedDate
    @Column(updatable = false)
    private Instant createdAt;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected LowStockAlert() {
    }

    public LowStockAlert(Item item, Outlet outlet, BigDecimal currentBalance,
                         BigDecimal minLevel, BigDecimal suggestedReorderQty) {
        this.item = item;
        this.outlet = outlet;
        this.currentBalance = currentBalance;
        this.minLevel = minLevel;
        this.suggestedReorderQty = suggestedReorderQty;
    }

    public static LowStockAlert create(Item item, Outlet outlet, BigDecimal currentBalance,
                                       BigDecimal minLevel, BigDecimal suggestedReorderQty) {
        return new LowStockAlert(item, outlet, currentBalance, minLevel, suggestedReorderQty);
    }

    public void acknowledge() {
        if (alertStatus != AlertStatus.ACTIVE) {
            throw new IllegalStateException("Can only acknowledge active alerts");
        }
        this.alertStatus = AlertStatus.ACKNOWLEDGED;
        this.acknowledgedAt = Instant.now();
    }

    public void resolve() {
        if (alertStatus == AlertStatus.RESOLVED) {
            throw new IllegalStateException("Alert already resolved");
        }
        this.alertStatus = AlertStatus.RESOLVED;
        this.resolvedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Item getItem() {
        return item;
    }

    public Outlet getOutlet() {
        return outlet;
    }

    public BigDecimal getCurrentBalance() {
        return currentBalance;
    }

    public BigDecimal getMinLevel() {
        return minLevel;
    }

    public BigDecimal getSuggestedReorderQty() {
        return suggestedReorderQty;
    }

    public AlertStatus getAlertStatus() {
        return alertStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LowStockAlert that = (LowStockAlert) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    public enum AlertStatus {
        ACTIVE,
        ACKNOWLEDGED,
        RESOLVED
    }
}
