package com.example.db_sync_system.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 同步日志实体类 - entityId 已修改为 String 以支持题目编号
 */
@Entity
@Table(name = "t_sync_log")
public class SyncLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "operation_type", nullable = false, length = 50)
    private String operationType;

    @Column(name = "entity_type", nullable = false, length = 50)
    private String entityType;

    // 【修改点】类型改为 String，长度设为 100 以容纳较长的编号
    @Column(name = "entity_id", length = 100)
    private String entityId;

    @Column(name = "source_database", nullable = false, length = 50)
    private String sourceDatabase;

    @Column(name = "description", columnDefinition = "NVARCHAR(MAX)")
    private String description;

    @Column(name = "status", nullable = false, length = 50)
    private String status;

    @Column(name = "error_message", columnDefinition = "NVARCHAR(MAX)")
    private String errorMessage;

    @Column(name = "operation_time", nullable = false)
    private LocalDateTime operationTime;

    @Column(name = "performed_by", length = 100)
    private String performedBy;

    @Column(name = "sync_duration")
    private Long syncDuration;

    public SyncLog() {
        this.operationTime = LocalDateTime.now();
    }

    public SyncLog(String operationType, String entityType, String sourceDatabase, String status) {
        this();
        this.operationType = operationType;
        this.entityType = entityType;
        this.sourceDatabase = sourceDatabase;
        this.status = status;
    }

    // Getter Setter
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOperationType() { return operationType; }
    public void setOperationType(String operationType) { this.operationType = operationType; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }

    public String getSourceDatabase() { return sourceDatabase; }
    public void setSourceDatabase(String sourceDatabase) { this.sourceDatabase = sourceDatabase; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public LocalDateTime getOperationTime() { return operationTime; }
    public void setOperationTime(LocalDateTime operationTime) { this.operationTime = operationTime; }

    public String getPerformedBy() { return performedBy; }
    public void setPerformedBy(String performedBy) { this.performedBy = performedBy; }

    public Long getSyncDuration() { return syncDuration; }
    public void setSyncDuration(Long syncDuration) { this.syncDuration = syncDuration; }
}