package com.omnistock.shared.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "audit_records")
public class AuditRecord {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "performed_by")
    private User performedBy;

    @ManyToOne
    @JoinColumn(name = "outlet_id")
    private Outlet outlet;

    @Enumerated(jakarta.persistence.EnumType.STRING)
    @Column(nullable = false)
    private AuditActionType actionType;

    @Column(nullable = false, length = 50)
    private String entityType;

    @Column(nullable = false)
    private UUID entityId;

    @Column(columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private String beforeValues;

    @Column(columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private String afterValues;

    @Column(nullable = false)
    private Instant timestamp;

    @Column(length = 100)
    private String sourceDocumentRef;

    private AuditRecord() {
    }

    private AuditRecord(User performedBy, Outlet outlet, AuditActionType actionType,
                        String entityType, UUID entityId, String beforeValues,
                        String afterValues, String sourceDocumentRef) {
        this.performedBy = performedBy;
        this.outlet = outlet;
        this.actionType = actionType;
        this.entityType = entityType;
        this.entityId = entityId;
        this.beforeValues = beforeValues;
        this.afterValues = afterValues;
        this.sourceDocumentRef = sourceDocumentRef;
        this.timestamp = Instant.now();
    }

    public static AuditRecord create(User performedBy, Outlet outlet, AuditActionType actionType,
                                     String entityType, UUID entityId, String beforeValues,
                                     String afterValues, String sourceDocumentRef) {
        return new AuditRecord(performedBy, outlet, actionType, entityType, entityId,
                beforeValues, afterValues, sourceDocumentRef);
    }

    public static AuditRecord create(User performedBy, AuditActionType actionType,
                                     String entityType, UUID entityId) {
        return new AuditRecord(performedBy, null, actionType, entityType, entityId,
                null, null, null);
    }

    public UUID getId() {
        return id;
    }

    public User getPerformedBy() {
        return performedBy;
    }

    public Outlet getOutlet() {
        return outlet;
    }

    public AuditActionType getActionType() {
        return actionType;
    }

    public String getEntityType() {
        return entityType;
    }

    public UUID getEntityId() {
        return entityId;
    }

    public String getBeforeValues() {
        return beforeValues;
    }

    public String getAfterValues() {
        return afterValues;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String getSourceDocumentRef() {
        return sourceDocumentRef;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AuditRecord that = (AuditRecord) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
