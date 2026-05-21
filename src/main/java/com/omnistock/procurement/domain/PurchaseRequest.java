package com.omnistock.procurement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.ParamDef;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "purchase_request")
@EntityListeners(AuditingEntityListener.class)
@FilterDef(name = "procurementOutletScope", parameters = @ParamDef(name = "outletIds", type = java.util.UUID[].class))
@Filter(name = "procurementOutletScope", condition = "outlet_id IN (:outletIds)")
public class PurchaseRequest {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @Column(name = "pr_number", nullable = false, unique = true, length = 50)
    private String prNumber;

    @Column(name = "outlet_id", nullable = false)
    private UUID outletId;

    @Column(name = "requester_id", nullable = false)
    private UUID requesterId;

    @Column(name = "preferred_supplier_id", nullable = false)
    private UUID preferredSupplierId;

    @Enumerated(jakarta.persistence.EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PRStatus status;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(length = 500)
    private String notes;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "approved_at")
    private Instant approvedAt;

    public PurchaseRequest() {
    }

    private PurchaseRequest(String prNumber, UUID outletId, UUID requesterId,
                            UUID preferredSupplierId, String notes) {
        this.prNumber = prNumber;
        this.outletId = outletId;
        this.requesterId = requesterId;
        this.preferredSupplierId = preferredSupplierId;
        this.status = PRStatus.DRAFT;
        this.notes = notes;
    }

    public static PurchaseRequest create(String prNumber, UUID outletId, UUID requesterId,
                                         UUID preferredSupplierId, String notes) {
        return new PurchaseRequest(prNumber, outletId, requesterId, preferredSupplierId, notes);
    }

    public void submit() {
        if (!status.canTransitionTo(PRStatus.SUBMITTED)) {
            throw new IllegalStateException("Cannot submit PR with status: " + status);
        }
        this.status = PRStatus.SUBMITTED;
        this.submittedAt = Instant.now();
    }

    public void approve() {
        if (!status.canTransitionTo(PRStatus.APPROVED)) {
            throw new IllegalStateException("Cannot approve PR with status: " + status);
        }
        this.status = PRStatus.APPROVED;
        this.approvedAt = Instant.now();
    }

    public void reject(String reason) {
        if (!status.canTransitionTo(PRStatus.REJECTED)) {
            throw new IllegalStateException("Cannot reject PR with status: " + status);
        }
        this.status = PRStatus.REJECTED;
        this.rejectionReason = reason;
    }

    public UUID getId() {
        return id;
    }

    public String getPrNumber() {
        return prNumber;
    }

    public UUID getOutletId() {
        return outletId;
    }

    public UUID getRequesterId() {
        return requesterId;
    }

    public UUID getPreferredSupplierId() {
        return preferredSupplierId;
    }

    public PRStatus getStatus() {
        return status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PurchaseRequest that = (PurchaseRequest) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
