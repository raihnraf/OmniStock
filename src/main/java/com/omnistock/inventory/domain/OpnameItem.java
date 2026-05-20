package com.omnistock.inventory.domain;

import com.omnistock.shared.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.GenericGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "opname_items")
public class OpnameItem {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "opname_session_id", nullable = false)
    private OpnameSession session;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(name = "system_quantity", nullable = false, precision = 12, scale = 4)
    private BigDecimal systemQuantity;

    @Column(name = "physical_quantity", nullable = false, precision = 12, scale = 4)
    private BigDecimal physicalQuantity;

    @Column(precision = 12, scale = 4)
    private BigDecimal variance;

    @Column(name = "unit_cost", precision = 12, scale = 4)
    private BigDecimal unitCost;

    @Column(name = "variance_value", precision = 14, scale = 4)
    private BigDecimal varianceValue;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "counted_by")
    private User countedBy;

    @Column(name = "counted_at")
    private Instant countedAt;

    @Column(length = 500)
    private String notes;

    protected OpnameItem() {
    }

    public OpnameItem(OpnameSession session, Item item, BigDecimal systemQuantity,
                      BigDecimal physicalQuantity, BigDecimal unitCost, User countedBy) {
        this.session = session;
        this.item = item;
        this.systemQuantity = systemQuantity;
        this.physicalQuantity = physicalQuantity;
        this.unitCost = unitCost;
        this.countedBy = countedBy;
        this.countedAt = Instant.now();
        computeVariance();
    }

    public static OpnameItem create(OpnameSession session, Item item, BigDecimal systemQuantity,
                                    BigDecimal physicalQuantity, BigDecimal unitCost, User countedBy) {
        return new OpnameItem(session, item, systemQuantity, physicalQuantity, unitCost, countedBy);
    }

    public void updatePhysicalQuantity(BigDecimal physicalQuantity) {
        this.physicalQuantity = physicalQuantity;
        this.countedAt = Instant.now();
        computeVariance();
    }

    private void computeVariance() {
        this.variance = physicalQuantity.subtract(systemQuantity);
        if (unitCost != null) {
            this.varianceValue = variance.multiply(unitCost);
        }
    }

    public UUID getId() {
        return id;
    }

    public OpnameSession getSession() {
        return session;
    }

    public Item getItem() {
        return item;
    }

    public BigDecimal getSystemQuantity() {
        return systemQuantity;
    }

    public BigDecimal getPhysicalQuantity() {
        return physicalQuantity;
    }

    public BigDecimal getVariance() {
        return variance;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public BigDecimal getVarianceValue() {
        return varianceValue;
    }

    public User getCountedBy() {
        return countedBy;
    }

    public Instant getCountedAt() {
        return countedAt;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        OpnameItem that = (OpnameItem) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
