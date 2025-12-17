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

    // 基本查询方法
    List<new_SyncLog> findTop100ByOrderBySyncTimeDesc();
    List<new_SyncLog> findByStatus(String status);
    List<new_SyncLog> findBySyncTimeBetween(LocalDateTime start, LocalDateTime end);
    List<new_SyncLog> findByTableName(String tableName);
    List<new_SyncLog> findByOperation(String operation);
    List<new_SyncLog> findBySourceDb(String sourceDb);
    List<new_SyncLog> findByTableNameAndStatus(String tableName, String status);

    // 统计方法
    Long countBySyncTimeBetween(LocalDateTime start, LocalDateTime end);
    Long countByTableNameAndSyncTimeBetween(String tableName, LocalDateTime start, LocalDateTime end);
    Long countByTableNameAndStatusAndSyncTimeBetween(String tableName, String status, LocalDateTime start, LocalDateTime end);

    // 分组统计
    @Query("SELECT l.status, COUNT(l) FROM new_SyncLog l GROUP BY l.status")
    List<Object[]> countByStatus();

    @Query("SELECT l.tableName, COUNT(l) FROM new_SyncLog l GROUP BY l.tableName")
    List<Object[]> countByTableName();

    @Query("SELECT l.status, COUNT(l) FROM new_SyncLog l WHERE l.tableName = :tableName GROUP BY l.status")
    List<Object[]> countByTableNameAndStatus(@Param("tableName") String tableName);

    // 平均耗时
    @Query("SELECT AVG(l.syncDuration) FROM new_SyncLog l WHERE l.tableName = :tableName AND l.syncDuration IS NOT NULL")
    Long getAverageSyncDurationByTableName(@Param("tableName") String tableName);
}