package com.omnistock.costcontrol.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.GenericGenerator;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "recipe_line_items")
public class RecipeLineItem {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipe_id", nullable = false)
    private Recipe recipe;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(nullable = false, precision = 10, scale = 4)
    private BigDecimal quantity;

    @Column(nullable = false, length = 30)
    private String unit;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public RecipeLineItem() {}

    private RecipeLineItem(UUID itemId, BigDecimal quantity, String unit) {
        this.itemId = itemId;
        this.quantity = quantity;
        this.unit = unit;
    }

    public static RecipeLineItem create(UUID itemId, BigDecimal quantity, String unit) {
        return new RecipeLineItem(itemId, quantity, unit);
    }

    public void setRecipe(Recipe recipe) { this.recipe = recipe; }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Recipe getRecipe() { return recipe; }
    public UUID getItemId() { return itemId; }
    public void setItemId(UUID itemId) { this.itemId = itemId; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RecipeLineItem that = (RecipeLineItem) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
