package com.omnistock.inventory.domain;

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
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "unit_conversions")
public class UnitConversion {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(name = "from_unit", nullable = false, length = 30)
    private String fromUnit;

    @Column(name = "to_unit", nullable = false, length = 30)
    private String toUnit;

    @Column(nullable = false, precision = 12, scale = 6)
    private BigDecimal factor;

    protected UnitConversion() {
    }

    public UnitConversion(Item item, String fromUnit, String toUnit, BigDecimal factor) {
        if (factor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Conversion factor must be greater than zero");
        }
        this.item = item;
        this.fromUnit = fromUnit;
        this.toUnit = toUnit;
        this.factor = factor;
    }

    public static UnitConversion create(Item item, String fromUnit, String toUnit, BigDecimal factor) {
        return new UnitConversion(item, fromUnit, toUnit, factor);
    }

    public UUID getId() {
        return id;
    }

    public Item getItem() {
        return item;
    }

    public String getFromUnit() {
        return fromUnit;
    }

    public String getToUnit() {
        return toUnit;
    }

    public BigDecimal getFactor() {
        return factor;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UnitConversion that = (UnitConversion) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
