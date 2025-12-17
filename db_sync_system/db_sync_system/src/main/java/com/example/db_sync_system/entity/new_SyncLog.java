package com.example.db_sync_system.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 精简版五表同步日志实体类 - 专用于SQL Server
 */
@Entity
@Table(name = "t_table_sync_log")
public class new_SyncLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // 自增主键，唯一标识日志记录

    // 核心同步信息
    @Column(name = "operation", nullable = false, length = 20)
    private String operation; // CREATE, UPDATE, DELETE

    @Column(name = "table_name", nullable = false, length = 20)
    private String tableName; // Student, Teacher, Course, SC, TC

    @Column(name = "record_id", length = 50)
    private String recordId; // 主键值

    @Column(name = "source_db", nullable = false, length = 20)
    private String sourceDb; // sqlserver, oracle, mysql

    @Column(name = "target_db", nullable = false, length = 50)
    private String targetDb; // 目标数据库，如 "oracle,mysql"

    // 状态和基本信息
    @Column(name = "status", nullable = false, length = 20)
    private String status; // SUCCESS, FAILED

    @Column(name = "message", length = 500)
    private String message; // 简化的描述或错误信息

    @Column(name = "sync_time", nullable = false)
    private LocalDateTime syncTime;

    @Column(name = "operator", length = 50)
    private String operator; // 操作者

    @Column(name = "sync_duration")
    private Long syncDuration; // 同步耗时（毫秒）

    @Column(name = "sync_type")
    private String syncType = "MANUAL_OPERATION";

    // 构造函数
    public new_SyncLog() {
        this.syncTime = LocalDateTime.now();
    }

    public new_SyncLog(String operation, String tableName, String sourceDb, String targetDb, String status) {
        this();
        this.operation = operation;
        this.tableName = tableName;
        this.sourceDb = sourceDb;
        this.targetDb = targetDb;
        this.status = status;
    }

    // Getter 和 Setter 方法
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOperation() { return operation; }
    public void setOperation(String operation) { this.operation = operation; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getRecordId() { return recordId; }
    public void setRecordId(String recordId) { this.recordId = recordId; }

    public String getSourceDb() { return sourceDb; }
    public void setSourceDb(String sourceDb) { this.sourceDb = sourceDb; }

    public String getTargetDb() { return targetDb; }
    public void setTargetDb(String targetDb) { this.targetDb = targetDb; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public LocalDateTime getSyncTime() { return syncTime; }
    public void setSyncTime(LocalDateTime syncTime) { this.syncTime = syncTime; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }

    public Long getSyncDuration() { return syncDuration; }
    public void setSyncDuration(Long syncDuration) { this.syncDuration = syncDuration; }

    // 添加相应的getter和setter方法
    public String getSyncType() { return syncType; }

    public void setSyncType(String syncType) { this.syncType = syncType; }
}