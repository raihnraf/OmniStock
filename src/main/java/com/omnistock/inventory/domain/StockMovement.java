package com.omnistock.inventory.domain;

import com.omnistock.shared.domain.Outlet;
import com.omnistock.shared.domain.User;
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
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.ParamDef;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "stock_movements")
@EntityListeners(AuditingEntityListener.class)
@FilterDef(name = "inventoryOutletScope", parameters = @ParamDef(name = "outletIds", type = java.util.UUID[].class))
@Filter(name = "inventoryOutletScope", condition = "outlet_id IN (:outletIds)")
public class StockMovement {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "outlet_id", nullable = false)
    private Outlet outlet;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 20)
    private MovementType movementType;

    @Column(nullable = false, precision = 12, scale = 4)
    private BigDecimal quantity;

    @Column(name = "unit_cost", precision = 12, scale = 4)
    private BigDecimal unitCost;

    @Column(name = "reference_id")
    private UUID referenceId;

    @Column(name = "reference_type", length = 50)
    private String referenceType;

    @Column(length = 100)
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    protected StockMovement() {
    }

    private StockMovement(Item item, Outlet outlet, MovementType movementType,
                          BigDecimal quantity, BigDecimal unitCost, UUID referenceId,
                          String referenceType, String reason, User createdBy) {
        this.item = item;
        this.outlet = outlet;
        this.movementType = movementType;
        this.quantity = quantity;
        this.unitCost = unitCost;
        this.referenceId = referenceId;
        this.referenceType = referenceType;
        this.reason = reason;
        this.createdBy = createdBy;
    }

    public static StockMovement stockIn(Item item, Outlet outlet, BigDecimal quantity,
                                        BigDecimal unitCost, String reason,
                                        UUID referenceId, String referenceType,
                                        User createdBy) {
        return new StockMovement(item, outlet, MovementType.STOCK_IN,
                quantity.abs(), unitCost, referenceId, referenceType, reason, createdBy);
    }

    public static StockMovement stockOut(Item item, Outlet outlet, BigDecimal quantity,
                                         String reason, UUID referenceId,
                                         String referenceType, User createdBy) {
        return new StockMovement(item, outlet, MovementType.STOCK_OUT,
                quantity.abs().negate(), null, referenceId, referenceType, reason, createdBy);
    }

    public static StockMovement adjustment(Item item, Outlet outlet, BigDecimal quantity,
                                           String reason, UUID referenceId,
                                           String referenceType, User createdBy) {
        return new StockMovement(item, outlet, MovementType.ADJUSTMENT,
                quantity, null, referenceId, referenceType, reason, createdBy);
    }

    public static StockMovement waste(Item item, Outlet outlet, BigDecimal quantity,
                                      String reason, User createdBy) {
        return new StockMovement(item, outlet, MovementType.WASTE,
                quantity.abs().negate(), null, null, null, reason, createdBy);
    }

    public static StockMovement opname(Item item, Outlet outlet, BigDecimal quantity,
                                       UUID referenceId, User createdBy) {
        return new StockMovement(item, outlet, MovementType.OPNAME,
                quantity, null, referenceId, "OPNAME", null, createdBy);
    }

    public static StockMovement transferOut(Item item, Outlet outlet, BigDecimal quantity,
                                            UUID referenceId, User createdBy) {
        return new StockMovement(item, outlet, MovementType.TRANSFER,
                quantity.abs().negate(), null, referenceId, "TRANSFER", null, createdBy);
    }

    public static StockMovement transferIn(Item item, Outlet outlet, BigDecimal quantity,
                                           BigDecimal unitCost, UUID referenceId, User createdBy) {
        return new StockMovement(item, outlet, MovementType.TRANSFER,
                quantity.abs(), unitCost, referenceId, "TRANSFER", null, createdBy);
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

    public MovementType getMovementType() {
        return movementType;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public UUID getReferenceId() {
        return referenceId;
    }

    public String getReferenceType() {
        return referenceType;
    }

    public String getReason() {
        return reason;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        StockMovement that = (StockMovement) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
