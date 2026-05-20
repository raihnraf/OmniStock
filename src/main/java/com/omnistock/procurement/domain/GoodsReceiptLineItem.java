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
@Table(name = "goods_receipt_line_item")
@EntityListeners(AuditingEntityListener.class)
public class GoodsReceiptLineItem {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @Column(name = "goods_receipt_id", nullable = false)
    private UUID goodsReceiptId;

    @Column(name = "po_line_item_id", nullable = false)
    private UUID poLineItemId;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "actual_quantity", nullable = false, precision = 12, scale = 2)
    private BigDecimal actualQuantity;

    @Column(name = "actual_unit_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal actualUnitCost;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    public GoodsReceiptLineItem() {
    }

    private GoodsReceiptLineItem(UUID goodsReceiptId, UUID poLineItemId, UUID itemId,
                                 BigDecimal actualQuantity, BigDecimal actualUnitCost) {
        this.goodsReceiptId = goodsReceiptId;
        this.poLineItemId = poLineItemId;
        this.itemId = itemId;
        this.actualQuantity = actualQuantity;
        this.actualUnitCost = actualUnitCost;
    }

    public static GoodsReceiptLineItem create(UUID goodsReceiptId, UUID poLineItemId, UUID itemId,
                                              BigDecimal actualQuantity, BigDecimal actualUnitCost) {
        return new GoodsReceiptLineItem(goodsReceiptId, poLineItemId, itemId, actualQuantity, actualUnitCost);
    }

    public UUID getId() {
        return id;
    }

    public UUID getGoodsReceiptId() {
        return goodsReceiptId;
    }

    public UUID getPoLineItemId() {
        return poLineItemId;
    }

    public UUID getItemId() {
        return itemId;
    }

    public BigDecimal getActualQuantity() {
        return actualQuantity;
    }

    public BigDecimal getActualUnitCost() {
        return actualUnitCost;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GoodsReceiptLineItem that = (GoodsReceiptLineItem) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
