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
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "opname_sessions")
@EntityListeners(AuditingEntityListener.class)
@FilterDef(name = "inventoryOutletScope", parameters = @ParamDef(name = "outletIds", type = java.util.UUID[].class))
@Filter(name = "inventoryOutletScope", condition = "outlet_id IN (:outletIds)")
public class OpnameSession {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "outlet_id", nullable = false)
    private Outlet outlet;

    @Column(name = "period_start", nullable = false)
    private LocalDate periodStart;

    @Column(name = "period_end", nullable = false)
    private LocalDate periodEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OpnameStatus status = OpnameStatus.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by")
    private User approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "adjusted_at")
    private Instant adjustedAt;

    @CreatedDate
    @Column(updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    protected OpnameSession() {
    }

    public OpnameSession(Outlet outlet, LocalDate periodStart, LocalDate periodEnd, User createdBy) {
        this.outlet = outlet;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.createdBy = createdBy;
    }

    public static OpnameSession create(Outlet outlet, LocalDate periodStart, LocalDate periodEnd, User createdBy) {
        return new OpnameSession(outlet, periodStart, periodEnd, createdBy);
    }

    public void submit(User submittedBy) {
        if (!status.canTransitionTo(OpnameStatus.SUBMITTED)) {
            throw new IllegalStateException("Cannot submit session in status: " + status);
        }
        this.status = OpnameStatus.SUBMITTED;
        this.submittedAt = Instant.now();
    }

    public void approve(User approvedBy) {
        if (!status.canTransitionTo(OpnameStatus.APPROVED)) {
            throw new IllegalStateException("Cannot approve session in status: " + status);
        }
        this.status = OpnameStatus.APPROVED;
        this.approvedBy = approvedBy;
        this.approvedAt = Instant.now();
    }

    public void markAdjusted() {
        if (!status.canTransitionTo(OpnameStatus.ADJUSTED)) {
            throw new IllegalStateException("Cannot mark adjusted in status: " + status);
        }
        this.status = OpnameStatus.ADJUSTED;
        this.adjustedAt = Instant.now();
    }

    public void cancel(User cancelledBy) {
        if (status == OpnameStatus.ADJUSTED || status == OpnameStatus.CANCELLED) {
            throw new IllegalStateException("Cannot cancel terminal session in status: " + status);
        }
        this.status = OpnameStatus.CANCELLED;
    }

    public boolean isDraft() {
        return status == OpnameStatus.DRAFT;
    }

    public boolean isTerminal() {
        return status == OpnameStatus.ADJUSTED || status == OpnameStatus.CANCELLED;
    }

    public UUID getId() {
        return id;
    }

    public Outlet getOutlet() {
        return outlet;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public OpnameStatus getStatus() {
        return status;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public User getApprovedBy() {
        return approvedBy;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public Instant getAdjustedAt() {
        return adjustedAt;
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
        OpnameSession that = (OpnameSession) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
