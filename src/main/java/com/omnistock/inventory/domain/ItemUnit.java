package com.omnistock.inventory.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.GenericGenerator;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "item_units")
public class ItemUnit {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(name = "unit_name", nullable = false, length = 30)
    private String unitName;

    @Enumerated(EnumType.STRING)
    @Column(name = "unit_type", nullable = false, length = 20)
    private UnitType unitType;

    @Column(name = "factor_to_base", nullable = false, precision = 12, scale = 6)
    private BigDecimal factorToBase;

    protected ItemUnit() {
    }

    public ItemUnit(Item item, String unitName, UnitType unitType, BigDecimal factorToBase) {
        this.item = item;
        this.unitName = unitName;
        this.unitType = unitType;
        this.factorToBase = factorToBase;
    }

    public static ItemUnit create(Item item, String unitName, UnitType unitType, BigDecimal factorToBase) {
        return new ItemUnit(item, unitName, unitType, factorToBase);
    }

    public UUID getId() {
        return id;
    }

    public Item getItem() {
        return item;
    }

    public String getUnitName() {
        return unitName;
    }

    public UnitType getUnitType() {
        return unitType;
    }

    public BigDecimal getFactorToBase() {
        return factorToBase;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ItemUnit itemUnit = (ItemUnit) o;
        return Objects.equals(id, itemUnit.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    public enum UnitType {
        PURCHASE,
        COUNT,
        RECIPE
    }
}
