package com.omnistock.inventory.domain;

import com.omnistock.shared.domain.Outlet;
import com.omnistock.shared.domain.User;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.ParamDef;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "stock_transfers")
@EntityListeners(AuditingEntityListener.class)
@FilterDef(name = "inventoryOutletScope", parameters = @ParamDef(name = "outletIds", type = java.util.UUID[].class))
@Filter(name = "inventoryOutletScope", condition = "source_outlet_id IN (:outletIds) OR destination_outlet_id IN (:outletIds)")
public class StockTransfer {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @Column(name = "transfer_number", unique = true, nullable = false, length = 30)
    private String transferNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_outlet_id", nullable = false)
    private Outlet sourceOutlet;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_outlet_id", nullable = false)
    private Outlet destinationOutlet;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransferStatus status = TransferStatus.PENDING;

    @Column(length = 500)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dispatched_by")
    private User dispatchedBy;

    @Column(name = "dispatched_at")
    private Instant dispatchedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "received_by")
    private User receivedBy;

    @Column(name = "received_at")
    private Instant receivedAt;

    @OneToMany(mappedBy = "transfer", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TransferLineItem> lineItems = new ArrayList<>();

    @CreatedDate
    @Column(updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    protected StockTransfer() {
    }

    public StockTransfer(String transferNumber, Outlet sourceOutlet, Outlet destinationOutlet, User createdBy) {
        this.transferNumber = transferNumber;
        this.sourceOutlet = sourceOutlet;
        this.destinationOutlet = destinationOutlet;
        this.createdBy = createdBy;
    }

    public static StockTransfer create(String transferNumber, Outlet sourceOutlet, Outlet destinationOutlet, User createdBy) {
        return new StockTransfer(transferNumber, sourceOutlet, destinationOutlet, createdBy);
    }

    public void addLineItem(TransferLineItem lineItem) {
        lineItems.add(lineItem);
        lineItem.setTransfer(this);
    }

    public void dispatch(User dispatchedBy) {
        if (!status.canTransitionTo(TransferStatus.DISPATCHED)) {
            throw new IllegalStateException("Cannot dispatch transfer in status: " + status);
        }
        this.status = TransferStatus.DISPATCHED;
        this.dispatchedBy = dispatchedBy;
        this.dispatchedAt = Instant.now();
    }

    public void receive(User receivedBy) {
        if (!status.canTransitionTo(TransferStatus.RECEIVED)) {
            throw new IllegalStateException("Cannot receive transfer in status: " + status);
        }
        this.status = TransferStatus.RECEIVED;
        this.receivedBy = receivedBy;
        this.receivedAt = Instant.now();
    }

    public void cancel(User cancelledBy) {
        if (!status.canTransitionTo(TransferStatus.CANCELLED)) {
            throw new IllegalStateException("Cannot cancel transfer in status: " + status);
        }
        this.status = TransferStatus.CANCELLED;
    }

    public boolean isInTransit() {
        return status == TransferStatus.DISPATCHED;
    }

    public UUID getId() {
        return id;
    }

    public String getTransferNumber() {
        return transferNumber;
    }

    public Outlet getSourceOutlet() {
        return sourceOutlet;
    }

    public Outlet getDestinationOutlet() {
        return destinationOutlet;
    }

    public TransferStatus getStatus() {
        return status;
    }

    public String getNotes() {
        return notes;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public User getDispatchedBy() {
        return dispatchedBy;
    }

    public Instant getDispatchedAt() {
        return dispatchedAt;
    }

    public User getReceivedBy() {
        return receivedBy;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public List<TransferLineItem> getLineItems() {
        return lineItems;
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
        StockTransfer that = (StockTransfer) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
