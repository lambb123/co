package com.example.db_sync_system.repo.sqlserver;

import com.example.db_sync_system.entity.new_SyncLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NewSyncLogRepository extends JpaRepository<new_SyncLog, Long> {

    // =========================================================================
    // 1. 基本查询方法 (new_LogService 强依赖这些，必须存在)
    // =========================================================================

    // 按时间倒序查询前100条
    List<new_SyncLog> findTop100ByOrderBySyncTimeDesc();

    // 按状态查询
    List<new_SyncLog> findByStatus(String status);

    // 按时间范围查询
    List<new_SyncLog> findBySyncTimeBetween(LocalDateTime start, LocalDateTime end);

    // 按表名查询
    List<new_SyncLog> findByTableName(String tableName);

    // 按操作类型查询
    List<new_SyncLog> findByOperation(String operation);

    // 按源数据库查询
    List<new_SyncLog> findBySourceDb(String sourceDb);

    // 按表名和状态查询
    List<new_SyncLog> findByTableNameAndStatus(String tableName, String status);

    // ★★★ 之前报错缺失的方法，必须补上 ★★★
    List<new_SyncLog> findBySyncType(String syncType);

    // ★★★ 补全可能缺失的组合查询方法 ★★★
    List<new_SyncLog> findByTableNameAndSyncType(String tableName, String syncType);


    // =========================================================================
    // 2. 统计计数方法
    // =========================================================================

    Long countBySyncTimeBetween(LocalDateTime start, LocalDateTime end);

    Long countByTableNameAndSyncTimeBetween(String tableName, LocalDateTime start, LocalDateTime end);

    Long countByTableNameAndStatusAndSyncTimeBetween(String tableName, String status, LocalDateTime start, LocalDateTime end);


    // =========================================================================
    // 3. 分组统计查询 (@Query)
    // =========================================================================

    @Query("SELECT l.status, COUNT(l) FROM new_SyncLog l GROUP BY l.status")
    List<Object[]> countByStatus();

    @Query("SELECT l.tableName, COUNT(l) FROM new_SyncLog l GROUP BY l.tableName")
    List<Object[]> countByTableName();

    @Query("SELECT l.status, COUNT(l) FROM new_SyncLog l WHERE l.tableName = :tableName GROUP BY l.status")
    List<Object[]> countByTableNameAndStatus(@Param("tableName") String tableName);

    @Query("SELECT AVG(l.syncDuration) FROM new_SyncLog l WHERE l.tableName = :tableName AND l.syncDuration IS NOT NULL")
    Long getAverageSyncDurationByTableName(@Param("tableName") String tableName);


    // =========================================================================
    // 4. 按 SyncType 分组统计 (new_LogService 需要调用)
    // =========================================================================

    @Query("SELECT l.status, COUNT(l) FROM new_SyncLog l WHERE l.syncType = :syncType GROUP BY l.status")
    List<Object[]> countBySyncTypeAndStatus(@Param("syncType") String syncType);

    @Query("SELECT l.tableName, COUNT(l) FROM new_SyncLog l WHERE l.syncType = :syncType GROUP BY l.tableName")
    List<Object[]> countBySyncTypeAndTableName(@Param("syncType") String syncType);

    Long countBySyncTypeAndSyncTimeBetween(String syncType, LocalDateTime start, LocalDateTime end);


    // =========================================================================
    // 5. ScheduledSyncStatsService 专用统计查询
    // =========================================================================

    // 用于 getTodayStats
    List<new_SyncLog> findBySyncTypeInAndSyncTimeBetween(List<String> syncTypes, LocalDateTime start, LocalDateTime end);

    // 用于 getTableStats
    List<new_SyncLog> findByTableNameAndSyncTypeInAndSyncTimeBetween(String tableName, List<String> syncTypes, LocalDateTime start, LocalDateTime end);

    // 旧的分组统计方法 (保留)
    @Query("SELECT l.operation, MIN(l.syncTime), MAX(l.syncTime), COUNT(l), " +
            "SUM(CASE WHEN l.status = 'SUCCESS' THEN 1 ELSE 0 END), " +
            "SUM(CASE WHEN l.status = 'FAILED' THEN 1 ELSE 0 END), " +
            "AVG(l.syncDuration) " +
            "FROM new_SyncLog l " +
            "WHERE l.syncType IN :syncTypes AND l.syncTime BETWEEN :start AND :end " +
            "GROUP BY l.operation")
    List<Object[]> findTaskStatsByTypesAndDateRange(@Param("syncTypes") List<String> syncTypes,
                                                    @Param("start") LocalDateTime start,
                                                    @Param("end") LocalDateTime end);

    @Query("SELECT AVG(l.syncDuration) FROM new_SyncLog l " +
            "WHERE l.tableName = :tableName AND l.syncType IN :syncTypes " +
            "AND l.syncTime BETWEEN :start AND :end")
    Long getAverageSyncDurationByTableAndTypes(@Param("tableName") String tableName,
                                               @Param("syncTypes") List<String> syncTypes,
                                               @Param("start") LocalDateTime start,
                                               @Param("end") LocalDateTime end);


    // =========================================================================
    // ★★★ 6. 【核心新增】查询最近 100 条流水账，用于聚合计算 ★★★
    // =========================================================================

    /**
     * 查询指定操作类型的最近 100 条日志 (不分组，直接返回实体)
     * 用于前端“最近任务执行日志”列表，支持 Service 层进行聚合计算
     */
    List<new_SyncLog> findTop100ByOperationOrderBySyncTimeDesc(String operation);


    // =========================================================================
    // 7. 兼容性方法
    // =========================================================================

    List<new_SyncLog> findBySyncTypeAndSyncTimeBetween(String syncType, LocalDateTime start, LocalDateTime end);
}