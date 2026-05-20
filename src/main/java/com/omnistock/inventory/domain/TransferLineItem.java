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
@Table(name = "transfer_line_items")
public class TransferLineItem {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transfer_id", nullable = false)
    private StockTransfer transfer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(nullable = false, precision = 12, scale = 4)
    private BigDecimal quantity;

    @Column(name = "received_quantity", precision = 12, scale = 4)
    private BigDecimal receivedQuantity = BigDecimal.ZERO;

    @Column(name = "unit_cost", precision = 12, scale = 4)
    private BigDecimal unitCost;

    @Column(length = 200)
    private String notes;

    protected TransferLineItem() {
    }

    public TransferLineItem(StockTransfer transfer, Item item, BigDecimal quantity) {
        this.transfer = transfer;
        this.item = item;
        this.quantity = quantity;
    }

    public static TransferLineItem create(StockTransfer transfer, Item item, BigDecimal quantity) {
        return new TransferLineItem(transfer, item, quantity);
    }

    public void markReceived(BigDecimal actualReceived, BigDecimal cost) {
        if (actualReceived.compareTo(quantity) > 0) {
            throw new IllegalArgumentException("Received quantity cannot exceed ordered quantity");
        }
        this.receivedQuantity = actualReceived;
        this.unitCost = cost;
    }

    public void setTransfer(StockTransfer transfer) {
        this.transfer = transfer;
    }

    public UUID getId() {
        return id;
    }

    public StockTransfer getTransfer() {
        return transfer;
    }

    public Item getItem() {
        return item;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getReceivedQuantity() {
        return receivedQuantity;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public String getNotes() {
        return notes;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TransferLineItem that = (TransferLineItem) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
