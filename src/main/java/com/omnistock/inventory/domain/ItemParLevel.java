package com.omnistock.inventory.domain;

import com.omnistock.shared.domain.Outlet;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "item_par_levels")
@EntityListeners(AuditingEntityListener.class)
public class ItemParLevel {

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

    @Column(name = "min_level", nullable = false, precision = 12, scale = 4)
    private BigDecimal minLevel;

    @Column(name = "max_level", nullable = false, precision = 12, scale = 4)
    private BigDecimal maxLevel;

    @Column(name = "reorder_quantity", precision = 12, scale = 4)
    private BigDecimal reorderQuantity;

    @CreatedDate
    @Column(updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    protected ItemParLevel() {
    }

    public ItemParLevel(Item item, Outlet outlet, BigDecimal minLevel, BigDecimal maxLevel) {
        if (maxLevel.compareTo(minLevel) < 0) {
            throw new IllegalArgumentException("Max level must be >= min level");
        }
        this.item = item;
        this.outlet = outlet;
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
        this.reorderQuantity = maxLevel.subtract(minLevel);
    }

    public static ItemParLevel create(Item item, Outlet outlet, BigDecimal minLevel, BigDecimal maxLevel) {
        return new ItemParLevel(item, outlet, minLevel, maxLevel);
    }

    public void updateLevels(BigDecimal minLevel, BigDecimal maxLevel) {
        if (maxLevel.compareTo(minLevel) < 0) {
            throw new IllegalArgumentException("Max level must be >= min level");
        }
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
        this.reorderQuantity = maxLevel.subtract(minLevel);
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

    public BigDecimal getMinLevel() {
        return minLevel;
    }

    public BigDecimal getMaxLevel() {
        return maxLevel;
    }

    public BigDecimal getReorderQuantity() {
        return reorderQuantity;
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
        ItemParLevel that = (ItemParLevel) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
