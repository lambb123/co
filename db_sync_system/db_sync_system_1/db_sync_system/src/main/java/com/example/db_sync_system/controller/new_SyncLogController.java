package com.example.db_sync_system.controller;

import com.example.db_sync_system.entity.new_SyncLog;
import com.example.db_sync_system.service.new_LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/sync-logs")
@CrossOrigin(origins = "http://localhost:5173")
public class new_SyncLogController {

    @Autowired
    private new_LogService newLogService;

    // ==================== 基础查询操作 ====================

    /**
     * 获取所有同步日志（最近的100条记录）
     */
    @GetMapping
    public ResponseEntity<List<new_SyncLog>> getAllSyncLogs() {
        try {
            List<new_SyncLog> logs = newLogService.getRecentLogs();
            return ResponseEntity.ok(logs);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据ID获取单条日志记录
     */
    @GetMapping("/{id}")
    public ResponseEntity<new_SyncLog> getSyncLogById(@PathVariable Long id) {
        try {
            // 由于new_LogService没有提供根据ID查询的方法，这里需要先获取所有记录再过滤
            // 在实际项目中，建议在new_LogService中添加findById方法
            List<new_SyncLog> allLogs = newLogService.getRecentLogs();
            new_SyncLog log = allLogs.stream()
                    .filter(l -> l.getId().equals(id))
                    .findFirst()
                    .orElse(null);

            if (log != null) {
                return ResponseEntity.ok(log);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 条件查询 ====================

    /**
     * 根据状态查询日志
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<List<new_SyncLog>> getLogsByStatus(@PathVariable String status) {
        try {
            List<new_SyncLog> logs = newLogService.getLogsByStatus(status);
            return ResponseEntity.ok(logs);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据表名查询日志
     */
    @GetMapping("/table/{tableName}")
    public ResponseEntity<List<new_SyncLog>> getLogsByTable(@PathVariable String tableName) {
        try {
            List<new_SyncLog> logs = newLogService.getLogsByTable(tableName);
            return ResponseEntity.ok(logs);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据操作类型查询日志
     */
    @GetMapping("/operation/{operation}")
    public ResponseEntity<List<new_SyncLog>> getLogsByOperation(@PathVariable String operation) {
        try {
            List<new_SyncLog> logs = newLogService.getLogsByOperation(operation);
            return ResponseEntity.ok(logs);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据源数据库查询日志
     */
    @GetMapping("/source-db/{sourceDb}")
    public ResponseEntity<List<new_SyncLog>> getLogsBySourceDb(@PathVariable String sourceDb) {
        try {
            List<new_SyncLog> logs = newLogService.getLogsBySourceDb(sourceDb);
            return ResponseEntity.ok(logs);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据时间范围查询日志
     */
    @GetMapping("/time-range")
    public ResponseEntity<List<new_SyncLog>> getLogsByTimeRange(
            @RequestParam String startTime,
            @RequestParam String endTime) {
        try {
            LocalDateTime start = LocalDateTime.parse(startTime);
            LocalDateTime end = LocalDateTime.parse(endTime);
            List<new_SyncLog> logs = newLogService.getLogsByTimeRange(start, end);
            return ResponseEntity.ok(logs);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 复合查询 ====================

    /**
     * 根据表名和状态复合查询
     */
    @GetMapping("/table/{tableName}/status/{status}")
    public ResponseEntity<List<new_SyncLog>> getLogsByTableAndStatus(
            @PathVariable String tableName,
            @PathVariable String status) {
        try {
            List<new_SyncLog> logs = newLogService.getLogsByTableAndStatus(tableName, status);
            return ResponseEntity.ok(logs);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 统计信息 ====================

    /**
     * 获取同步统计信息
     */
    @GetMapping("/statistics/sync")
    public ResponseEntity<Object[]> getSyncStatistics() {
        try {
            Object[] statistics = newLogService.getSyncStatistics();
            return ResponseEntity.ok(statistics);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取表级别统计信息
     */
    @GetMapping("/statistics/table/{tableName}")
    public ResponseEntity<Object[]> getTableStatistics(@PathVariable String tableName) {
        try {
            Object[] statistics = newLogService.getTableStatistics(tableName);
            return ResponseEntity.ok(statistics);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取成功率统计
     */
    @GetMapping("/statistics/success-rate/{tableName}")
    public ResponseEntity<Double> getSuccessRate(
            @PathVariable String tableName,
            @RequestParam String startTime,
            @RequestParam String endTime) {
        try {
            LocalDateTime start = LocalDateTime.parse(startTime);
            LocalDateTime end = LocalDateTime.parse(endTime);
            Double successRate = newLogService.getSuccessRate(tableName, start, end);
            return ResponseEntity.ok(successRate);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取平均同步耗时
     */
    @GetMapping("/statistics/average-duration/{tableName}")
    public ResponseEntity<Long> getAverageSyncDuration(@PathVariable String tableName) {
        try {
            Long averageDuration = newLogService.getAverageSyncDuration(tableName);
            return ResponseEntity.ok(averageDuration);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 高级查询 ====================

    /**
     * 搜索日志（根据关键词搜索消息内容）
     * 注意：由于new_LogService没有提供消息搜索方法，这里需要先获取再过滤
     */
    @GetMapping("/search")
    public ResponseEntity<List<new_SyncLog>> searchLogsByMessage(@RequestParam String keyword) {
        try {
            List<new_SyncLog> allLogs = newLogService.getRecentLogs();
            List<new_SyncLog> filteredLogs = allLogs.stream()
                    .filter(log -> log.getMessage() != null &&
                            log.getMessage().toLowerCase().contains(keyword.toLowerCase()))
                    .toList();
            return ResponseEntity.ok(filteredLogs);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取操作类型列表（用于前端下拉选择）
     */
    @GetMapping("/operations")
    public ResponseEntity<List<String>> getOperationTypes() {
        try {
            List<new_SyncLog> allLogs = newLogService.getRecentLogs();
            List<String> operations = allLogs.stream()
                    .map(new_SyncLog::getOperation)
                    .distinct()
                    .toList();
            return ResponseEntity.ok(operations);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取表名列表（用于前端下拉选择）
     */
    @GetMapping("/tables")
    public ResponseEntity<List<String>> getTableNames() {
        try {
            List<new_SyncLog> allLogs = newLogService.getRecentLogs();
            List<String> tables = allLogs.stream()
                    .map(new_SyncLog::getTableName)
                    .distinct()
                    .toList();
            return ResponseEntity.ok(tables);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 健康检查 ====================

    /**
     * 健康检查端点
     */
    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Sync Log Controller is working properly");
    }
}