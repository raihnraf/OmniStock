package com.omnistock.costcontrol.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.ParamDef;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "sales_entries")
@EntityListeners(AuditingEntityListener.class)
@FilterDef(name = "costcontrolOutletScope", parameters = @ParamDef(name = "outletIds", type = UUID.class))
@Filter(name = "costcontrolOutletScope", condition = "outlet_id IN (:outletIds)")
public class SalesEntry {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @Column(name = "outlet_id", nullable = false)
    private UUID outletId;

    @Column(name = "recipe_id", nullable = false)
    private UUID recipeId;

    @Column(name = "quantity_sold", nullable = false, precision = 10, scale = 4)
    private BigDecimal quantitySold;

    @Column(name = "sale_date", nullable = false)
    private LocalDate saleDate;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    public SalesEntry() {}

    private SalesEntry(UUID outletId, UUID recipeId, BigDecimal quantitySold, LocalDate saleDate) {
        this.outletId = outletId;
        this.recipeId = recipeId;
        this.quantitySold = quantitySold;
        this.saleDate = saleDate;
    }

    public static SalesEntry create(UUID outletId, UUID recipeId, BigDecimal quantitySold, LocalDate saleDate) {
        return new SalesEntry(outletId, recipeId, quantitySold, saleDate);
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getOutletId() { return outletId; }
    public void setOutletId(UUID outletId) { this.outletId = outletId; }
    public UUID getRecipeId() { return recipeId; }
    public void setRecipeId(UUID recipeId) { this.recipeId = recipeId; }
    public BigDecimal getQuantitySold() { return quantitySold; }
    public void setQuantitySold(BigDecimal quantitySold) { this.quantitySold = quantitySold; }
    public LocalDate getSaleDate() { return saleDate; }
    public void setSaleDate(LocalDate saleDate) { this.saleDate = saleDate; }
    public Instant getCreatedAt() { return createdAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SalesEntry that = (SalesEntry) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
