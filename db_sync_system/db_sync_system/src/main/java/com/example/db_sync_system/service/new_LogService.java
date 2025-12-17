package com.example.db_sync_system.service;

import com.example.db_sync_system.entity.new_SyncLog;
import com.example.db_sync_system.repo.sqlserver.NewSyncLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 新的日志服务 - 专为五表同步设计
 * 适配 new_SyncLog 实体结构
 */
@Service
public class new_LogService {

    @Autowired
    private NewSyncLogRepository newSyncLogRepository;

    // 同步类型常量
    private static final String SYNC_TYPE_MANUAL = "MANUAL_OPERATION";
    private static final String SYNC_TYPE_SCHEDULED = "SCHEDULED_TASK";

    // ★★★ 修复点 1：定义批量同步类型常量 ★★★
    // 之前缺少这个定义，导致只能用 MANUAL
    private static final String SYNC_TYPE_BATCH = "BATCH_SYNC";

    /**
     * 核心日志记录方法（异步执行）- 适配五表同步结构
     * 默认重载：默认为手动操作
     */
    @Async
    public <ID> CompletableFuture<new_SyncLog> logSyncOperation(String operation, String tableName,
                                                                ID recordId, String sourceDb,
                                                                String targetDb, String status,
                                                                String message, String operator,
                                                                Long syncDuration) {
        return logSyncOperation(operation, tableName, recordId, sourceDb, targetDb,
                status, message, operator, syncDuration, SYNC_TYPE_MANUAL);
    }

    /**
     * 增强的日志记录方法 - 支持同步类型参数 (syncType)
     */
    @Async
    public <ID> CompletableFuture<new_SyncLog> logSyncOperation(String operation, String tableName,
                                                                ID recordId, String sourceDb,
                                                                String targetDb, String status,
                                                                String message, String operator,
                                                                Long syncDuration, String syncType) {
        new_SyncLog log = new new_SyncLog();
        log.setOperation(operation);
        log.setTableName(tableName);

        // 记录ID转换为字符串
        if (recordId != null) {
            log.setRecordId(recordId.toString());
        }

        log.setSourceDb(sourceDb);
        log.setTargetDb(targetDb);
        log.setStatus(status);
        log.setMessage(message);
        log.setOperator(operator);
        log.setSyncDuration(syncDuration);
        log.setSyncTime(LocalDateTime.now());
        log.setSyncType(syncType); // 设置同步类型

        new_SyncLog savedLog = newSyncLogRepository.save(log);
        return CompletableFuture.completedFuture(savedLog);
    }

    /**
     * 记录定时任务同步操作
     */
    @Async
    public <ID> CompletableFuture<new_SyncLog> logScheduledSync(String operation, String tableName,
                                                                ID recordId, String sourceDb,
                                                                String targetDb, String status,
                                                                String message, String operator,
                                                                Long syncDuration) {
        return logSyncOperation(operation, tableName, recordId, sourceDb, targetDb,
                status, message, operator, syncDuration, SYNC_TYPE_SCHEDULED);
    }

    /**
     * 记录成功同步
     */
    @Async
    public <ID> void logSuccess(String operation, String tableName, ID recordId,
                                String sourceDb, String targetDb, String message,
                                String operator, Long syncDuration) {
        logSyncOperation(operation, tableName, recordId, sourceDb, targetDb,
                "SUCCESS", message, operator, syncDuration, SYNC_TYPE_MANUAL);
    }

    /**
     * 记录失败同步
     */
    @Async
    public <ID> void logFailure(String operation, String tableName, ID recordId,
                                String sourceDb, String targetDb, String message,
                                String operator, Long syncDuration) {
        logSyncOperation(operation, tableName, recordId, sourceDb, targetDb,
                "FAILED", message, operator, syncDuration, SYNC_TYPE_MANUAL);
    }

    /**
     * 记录冲突
     */
    @Async
    public <ID> void logConflict(String operation, String tableName, ID recordId,
                                 String sourceDb, String targetDb, String message,
                                 String operator) {
        logSyncOperation(operation, tableName, recordId, sourceDb, targetDb,
                "CONFLICT", message, operator, null, SYNC_TYPE_MANUAL);
    }

    /**
     * 批量操作日志记录 - 适用于全量同步
     * ★★★ 修复点 2：这里必须传入 SYNC_TYPE_BATCH ★★★
     * 之前这里传的是 SYNC_TYPE_MANUAL，导致数据库里全是 MANUAL_OPERATION
     */
    @Async
    public void logBatchOperation(String operation, String tableName, String sourceDb,
                                  String targetDb, String status, String message,
                                  String operator, Long syncDuration, Integer recordCount) {
        String batchMessage = message + "，记录数：" + recordCount;

        // 修改：使用 SYNC_TYPE_BATCH
        logSyncOperation(operation, tableName, null, sourceDb, targetDb,
                status, batchMessage, operator, syncDuration, SYNC_TYPE_BATCH);
    }

    /**
     * 定时任务批量操作日志记录
     */
    @Async
    public void logScheduledBatchOperation(String operation, String tableName, String sourceDb,
                                           String targetDb, String status, String message,
                                           String operator, Long syncDuration, Integer recordCount) {
        String batchMessage = message + "，记录数：" + recordCount;
        logSyncOperation(operation, tableName, null, sourceDb, targetDb,
                status, batchMessage, operator, syncDuration, SYNC_TYPE_SCHEDULED);
    }

    // -----------------------------------------------------
    // 查询方法 - 保持不变
    // -----------------------------------------------------

    public List<new_SyncLog> getRecentLogs() {
        return newSyncLogRepository.findTop100ByOrderBySyncTimeDesc();
    }

    public List<new_SyncLog> getLogsByStatus(String status) {
        return newSyncLogRepository.findByStatus(status);
    }

    public List<new_SyncLog> getLogsByTimeRange(LocalDateTime start, LocalDateTime end) {
        return newSyncLogRepository.findBySyncTimeBetween(start, end);
    }

    public List<new_SyncLog> getLogsByTable(String tableName) {
        return newSyncLogRepository.findByTableName(tableName);
    }

    public List<new_SyncLog> getLogsByOperation(String operation) {
        return newSyncLogRepository.findByOperation(operation);
    }

    public List<new_SyncLog> getLogsBySourceDb(String sourceDb) {
        return newSyncLogRepository.findBySourceDb(sourceDb);
    }

    public List<new_SyncLog> getLogsByTableAndStatus(String tableName, String status) {
        return newSyncLogRepository.findByTableNameAndStatus(tableName, status);
    }

    public List<new_SyncLog> getLogsBySyncType(String syncType) {
        return newSyncLogRepository.findBySyncType(syncType);
    }

    public List<new_SyncLog> getLogsByTableAndSyncType(String tableName, String syncType) {
        return newSyncLogRepository.findByTableNameAndSyncType(tableName, syncType);
    }

    // -----------------------------------------------------
    // 统计方法 - 保持不变
    // -----------------------------------------------------

    public Object[] getSyncStatistics() {
        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime now = LocalDateTime.now();
        Long todayOperations = newSyncLogRepository.countBySyncTimeBetween(todayStart, now);
        List<Object[]> statusCounts = newSyncLogRepository.countByStatus();
        List<Object[]> tableCounts = newSyncLogRepository.countByTableName();
        return new Object[]{todayOperations, statusCounts, tableCounts};
    }

    public Object[] getTableStatistics(String tableName) {
        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime now = LocalDateTime.now();
        Long todayTableOperations = newSyncLogRepository.countByTableNameAndSyncTimeBetween(tableName, todayStart, now);
        List<Object[]> tableStatusCounts = newSyncLogRepository.countByTableNameAndStatus(tableName);
        return new Object[]{todayTableOperations, tableStatusCounts};
    }

    public Double getSuccessRate(String tableName, LocalDateTime start, LocalDateTime end) {
        Long total = newSyncLogRepository.countByTableNameAndSyncTimeBetween(tableName, start, end);
        Long success = newSyncLogRepository.countByTableNameAndStatusAndSyncTimeBetween(tableName, "SUCCESS", start, end);

        if (total == 0) {
            return 0.0;
        }
        return (success.doubleValue() / total.doubleValue()) * 100;
    }

    public Long getAverageSyncDuration(String tableName) {
        return newSyncLogRepository.getAverageSyncDurationByTableName(tableName);
    }

    public Object[] getScheduledTaskStatistics() {
        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime now = LocalDateTime.now();
        Long todayScheduledOperations = newSyncLogRepository.countBySyncTypeAndSyncTimeBetween(SYNC_TYPE_SCHEDULED, todayStart, now);
        List<Object[]> scheduledStatusCounts = newSyncLogRepository.countBySyncTypeAndStatus(SYNC_TYPE_SCHEDULED);
        List<Object[]> scheduledTableCounts = newSyncLogRepository.countBySyncTypeAndTableName(SYNC_TYPE_SCHEDULED);
        return new Object[]{todayScheduledOperations, scheduledStatusCounts, scheduledTableCounts};
    }
}