package com.example.db_sync_system.service;

import com.example.db_sync_system.entity.SyncLog;
import com.example.db_sync_system.repo.sqlserver.SyncLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
public class LogService {

    @Autowired
    private SyncLogRepository syncLogRepository;

    /**
     * 记录同步日志（异步执行，不影响主业务流程）- 支持泛型ID
     */
    @Async
    public <ID> CompletableFuture<SyncLog> logSyncOperation(String operationType, String entityType,
                                                            ID entityId, String sourceDatabase,
                                                            String status, String description,
                                                            String errorMessage, Long duration) {

        SyncLog log = new SyncLog();
        log.setOperationType(operationType);
        log.setEntityType(entityType);

        // 【修改点】移除 Long.valueOf() 转换，直接使用 toString()
        // 这样无论是 Long 类型的旧 ID 还是 String 类型的题目编号(如"Q001")都能正常存储
        if (entityId != null) {
            log.setEntityId(entityId.toString());
        }

        log.setSourceDatabase(sourceDatabase);
        log.setStatus(status);
        log.setDescription(description);
        log.setErrorMessage(errorMessage);
        log.setSyncDuration(duration);
        log.setOperationTime(LocalDateTime.now());

        SyncLog savedLog = syncLogRepository.save(log);
        return CompletableFuture.completedFuture(savedLog);
    }

    /**
     * 记录成功同步 - 支持泛型ID
     */
    @Async
    public <ID> void logSuccess(String operationType, String entityType, ID entityId,
                                String sourceDatabase, String description, Long duration) {
        logSyncOperation(operationType, entityType, entityId, sourceDatabase,
                "SUCCESS", description, null, duration);
    }

    /**
     * 记录失败同步 - 支持泛型ID
     */
    @Async
    public <ID> void logFailure(String operationType, String entityType, ID entityId,
                                String sourceDatabase, String description, String errorMessage, Long duration) {
        logSyncOperation(operationType, entityType, entityId, sourceDatabase,
                "FAILED", description, errorMessage, duration);
    }

    /**
     * 记录冲突 - 支持泛型ID
     */
    @Async
    public <ID> void logConflict(String operationType, String entityType, ID entityId,
                                 String sourceDatabase, String description, String conflictDetails) {
        logSyncOperation(operationType, entityType, entityId, sourceDatabase,
                "CONFLICT", description, conflictDetails, null);
    }

    /**
     * 查询日志方法
     */
    public List<SyncLog> getRecentLogs() {
        return syncLogRepository.findTop100ByOrderByOperationTimeDesc();
    }

    public List<SyncLog> getLogsByStatus(String status) {
        return syncLogRepository.findByStatus(status);
    }

    public List<SyncLog> getLogsByTimeRange(LocalDateTime start, LocalDateTime end) {
        return syncLogRepository.findByOperationTimeBetween(start, end);
    }

    /**
     * 获取同步统计信息
     */
    public Object[] getSyncStatistics() {
        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime now = LocalDateTime.now();

        Long todayOperations = syncLogRepository.countOperationsInPeriod(todayStart, now);
        List<Object[]> statusCounts = syncLogRepository.countByStatus();

        return new Object[]{todayOperations, statusCounts};
    }
}