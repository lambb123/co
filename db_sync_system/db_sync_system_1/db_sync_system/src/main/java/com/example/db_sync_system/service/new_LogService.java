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

    /**
     * 核心日志记录方法（异步执行）- 适配五表同步结构
     */
    @Async
    public <ID> CompletableFuture<new_SyncLog> logSyncOperation(String operation, String tableName,
                                                                ID recordId, String sourceDb,
                                                                String targetDb, String status,
                                                                String message, String operator,
                                                                Long syncDuration) {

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

        new_SyncLog savedLog = newSyncLogRepository.save(log);
        return CompletableFuture.completedFuture(savedLog);
    }

    /**
     * 记录成功同步 - 五表同步专用
     */
    @Async
    public <ID> void logSuccess(String operation, String tableName, ID recordId,
                                String sourceDb, String targetDb, String message,
                                String operator, Long syncDuration) {
        logSyncOperation(operation, tableName, recordId, sourceDb, targetDb,
                "SUCCESS", message, operator, syncDuration);
    }

    /**
     * 记录失败同步 - 五表同步专用
     */
    @Async
    public <ID> void logFailure(String operation, String tableName, ID recordId,
                                String sourceDb, String targetDb, String message,
                                String operator, Long syncDuration) {
        logSyncOperation(operation, tableName, recordId, sourceDb, targetDb,
                "FAILED", message, operator, syncDuration);
    }

    /**
     * 记录冲突 - 五表同步专用
     */
    @Async
    public <ID> void logConflict(String operation, String tableName, ID recordId,
                                 String sourceDb, String targetDb, String message,
                                 String operator) {
        logSyncOperation(operation, tableName, recordId, sourceDb, targetDb,
                "CONFLICT", message, operator, null);
    }

    /**
     * 批量操作日志记录 - 适用于全量同步
     */
    @Async
    public void logBatchOperation(String operation, String tableName, String sourceDb,
                                  String targetDb, String status, String message,
                                  String operator, Long syncDuration, Integer recordCount) {
        String batchMessage = message + "，记录数：" + recordCount;
        logSyncOperation(operation, tableName, null, sourceDb, targetDb,
                status, batchMessage, operator, syncDuration);
    }

    // -----------------------------------------------------
    // 查询方法 - 适配新的表结构
    // -----------------------------------------------------

    /**
     * 获取最近的日志记录
     */
    public List<new_SyncLog> getRecentLogs() {
        return newSyncLogRepository.findTop100ByOrderBySyncTimeDesc();
    }

    /**
     * 根据状态查询日志
     */
    public List<new_SyncLog> getLogsByStatus(String status) {
        return newSyncLogRepository.findByStatus(status);
    }

    /**
     * 根据时间范围查询日志
     */
    public List<new_SyncLog> getLogsByTimeRange(LocalDateTime start, LocalDateTime end) {
        return newSyncLogRepository.findBySyncTimeBetween(start, end);
    }

    /**
     * 根据表名查询日志
     */
    public List<new_SyncLog> getLogsByTable(String tableName) {
        return newSyncLogRepository.findByTableName(tableName);
    }

    /**
     * 根据操作类型查询日志
     */
    public List<new_SyncLog> getLogsByOperation(String operation) {
        return newSyncLogRepository.findByOperation(operation);
    }

    /**
     * 根据源数据库查询日志
     */
    public List<new_SyncLog> getLogsBySourceDb(String sourceDb) {
        return newSyncLogRepository.findBySourceDb(sourceDb);
    }

    /**
     * 复合查询 - 表名和状态
     */
    public List<new_SyncLog> getLogsByTableAndStatus(String tableName, String status) {
        return newSyncLogRepository.findByTableNameAndStatus(tableName, status);
    }

    // -----------------------------------------------------
    // 统计方法 - 适配新的表结构
    // -----------------------------------------------------

    /**
     * 获取同步统计信息
     */
    public Object[] getSyncStatistics() {
        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime now = LocalDateTime.now();

        // 今日操作总数
        Long todayOperations = newSyncLogRepository.countBySyncTimeBetween(todayStart, now);

        // 按状态统计
        List<Object[]> statusCounts = newSyncLogRepository.countByStatus();

        // 按表统计
        List<Object[]> tableCounts = newSyncLogRepository.countByTableName();

        return new Object[]{todayOperations, statusCounts, tableCounts};
    }

    /**
     * 获取表级别的统计信息
     */
    public Object[] getTableStatistics(String tableName) {
        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime now = LocalDateTime.now();

        // 指定表的今日操作数
        Long todayTableOperations = newSyncLogRepository.countByTableNameAndSyncTimeBetween(tableName, todayStart, now);

        // 指定表的状态统计
        List<Object[]> tableStatusCounts = newSyncLogRepository.countByTableNameAndStatus(tableName);

        return new Object[]{todayTableOperations, tableStatusCounts};
    }

    /**
     * 获取成功率统计
     */
    public Double getSuccessRate(String tableName, LocalDateTime start, LocalDateTime end) {
        Long total = newSyncLogRepository.countByTableNameAndSyncTimeBetween(tableName, start, end);
        Long success = newSyncLogRepository.countByTableNameAndStatusAndSyncTimeBetween(tableName, "SUCCESS", start, end);

        if (total == 0) {
            return 0.0;
        }
        return (success.doubleValue() / total.doubleValue()) * 100;
    }

    /**
     * 获取平均同步耗时
     */
    public Long getAverageSyncDuration(String tableName) {
        return newSyncLogRepository.getAverageSyncDurationByTableName(tableName);
    }
}