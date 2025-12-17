package com.example.db_sync_system.repo.sqlserver;

import com.example.db_sync_system.entity.SyncLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SyncLogRepository extends JpaRepository<SyncLog, Long> {

    // 根据状态查询日志
    List<SyncLog> findByStatus(String status);

    // 根据操作类型查询日志
    List<SyncLog> findByOperationType(String operationType);

    // 根据时间范围查询日志
    List<SyncLog> findByOperationTimeBetween(LocalDateTime start, LocalDateTime end);

    // 查询最近的N条日志
    List<SyncLog> findTop100ByOrderByOperationTimeDesc();

    // 统计某段时间内的操作数量
    @Query("SELECT COUNT(s) FROM SyncLog s WHERE s.operationTime BETWEEN ?1 AND ?2")
    Long countOperationsInPeriod(LocalDateTime start, LocalDateTime end);

    // 按状态统计数量
    @Query("SELECT s.status, COUNT(s) FROM SyncLog s GROUP BY s.status")
    List<Object[]> countByStatus();
}