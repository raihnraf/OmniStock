package com.omnistock.costcontrol.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.ParamDef;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "recipes")
@EntityListeners(AuditingEntityListener.class)
@FilterDef(name = "costcontrolOutletScope", parameters = @ParamDef(name = "outletIds", type = UUID.class))
@Filter(name = "costcontrolOutletScope", condition = "outlet_id IN (:outletIds)")
public class Recipe {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @Column(name = "outlet_id", nullable = false)
    private UUID outletId;

    @Column(nullable = false, length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RecipeCategory category;

    @Column(name = "selling_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal sellingPrice;

    @Column(name = "yield_quantity", nullable = false, precision = 10, scale = 4)
    private BigDecimal yieldQuantity;

    @Column(name = "yield_unit", nullable = false, length = 30)
    private String yieldUnit;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RecipeLineItem> lineItems = new ArrayList<>();

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    public Recipe() {}

    private Recipe(UUID outletId, String name, RecipeCategory category,
                   BigDecimal sellingPrice, BigDecimal yieldQuantity, String yieldUnit) {
        this.outletId = outletId;
        this.name = name;
        this.category = category;
        this.sellingPrice = sellingPrice;
        this.yieldQuantity = yieldQuantity;
        this.yieldUnit = yieldUnit;
    }

    public static Recipe create(UUID outletId, String name, RecipeCategory category,
                                BigDecimal sellingPrice, BigDecimal yieldQuantity, String yieldUnit) {
        return new Recipe(outletId, name, category, sellingPrice, yieldQuantity, yieldUnit);
    }

    public void addLineItem(RecipeLineItem lineItem) {
        lineItems.add(lineItem);
        lineItem.setRecipe(this);
    }

    public void recalculateCost() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getOutletId() { return outletId; }
    public void setOutletId(UUID outletId) { this.outletId = outletId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public RecipeCategory getCategory() { return category; }
    public void setCategory(RecipeCategory category) { this.category = category; }
    public BigDecimal getSellingPrice() { return sellingPrice; }
    public void setSellingPrice(BigDecimal sellingPrice) { this.sellingPrice = sellingPrice; }
    public BigDecimal getYieldQuantity() { return yieldQuantity; }
    public void setYieldQuantity(BigDecimal yieldQuantity) { this.yieldQuantity = yieldQuantity; }
    public String getYieldUnit() { return yieldUnit; }
    public void setYieldUnit(String yieldUnit) { this.yieldUnit = yieldUnit; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public List<RecipeLineItem> getLineItems() { return lineItems; }
    public void setLineItems(List<RecipeLineItem> lineItems) { this.lineItems = lineItems; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Recipe recipe = (Recipe) o;
        return Objects.equals(id, recipe.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
