package com.example.db_sync_system.service;

import com.example.db_sync_system.entity.new_SyncLog;
import com.example.db_sync_system.repo.sqlserver.NewSyncLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class ScheduledSyncStatsService {

    @Autowired
    private NewSyncLogRepository newSyncLogRepository;

    // 包含所有需要统计的任务类型
    private static final List<String> ALL_TASK_TYPES = Arrays.asList("SCHEDULED_TASK", "BATCH_SYNC");

    public String startScheduledTask(String taskName, String description) {
        return UUID.randomUUID().toString();
    }

    public void endScheduledTask(String taskId, String taskName, boolean success,
                                 String message, long duration) {
    }

    private int extractRecordCount(String message) {
        try {
            if (message != null && message.contains("记录数：")) {
                String[] parts = message.split("记录数：");
                if (parts.length > 1) {
                    String numStr = parts[1].trim();
                    StringBuilder sb = new StringBuilder();
                    for (char c : numStr.toCharArray()) {
                        if (Character.isDigit(c)) {
                            sb.append(c);
                        } else {
                            break;
                        }
                    }
                    if (sb.length() > 0) {
                        return Integer.parseInt(sb.toString());
                    }
                }
            }
        } catch (Exception e) {
            // ignore
        }
        return 1;
    }

    /**
     * 获取今日任务统计 (顶部卡片) - 保持不变
     */
    public Map<String, Object> getTodayStats() {
        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime now = LocalDateTime.now();

        List<new_SyncLog> todayLogs = newSyncLogRepository.findBySyncTypeInAndSyncTimeBetween(
                ALL_TASK_TYPES, todayStart, now);

        long totalRecords = todayLogs.stream().mapToLong(log -> extractRecordCount(log.getMessage())).sum();
        long successRecords = todayLogs.stream()
                .filter(log -> "SUCCESS".equalsIgnoreCase(log.getStatus()) || "成功".equals(log.getStatus()))
                .mapToLong(log -> extractRecordCount(log.getMessage())).sum();
        long failureRecords = todayLogs.stream()
                .filter(log -> {
                    String s = log.getStatus();
                    return "FAILED".equalsIgnoreCase(s) || "CONFLICT".equalsIgnoreCase(s) || "失败".equals(s) || "冲突".equals(s);
                })
                .mapToLong(log -> extractRecordCount(log.getMessage())).sum();

        double successRate = totalRecords > 0 ? (successRecords * 100.0 / totalRecords) : 0.0;

        Map<String, Object> stats = new HashMap<>();
        stats.put("date", todayStart.toLocalDate().toString());
        stats.put("totalEntries", totalRecords);
        stats.put("successCount", successRecords);
        stats.put("failureCount", failureRecords);
        stats.put("successRate", String.format("%.2f%%", successRate));
        stats.put("totalTasks", todayLogs.stream().map(new_SyncLog::getOperation).distinct().count());
        return stats;
    }

    // =========================================================================
    // ★★★ 核心修复：聚合全量同步日志，计算总耗时 ★★★
    // =========================================================================
    public List<Map<String, Object>> getTaskExecutions() {
        // 1. 获取最近 100 条 BATCH_SYNC 日志 (确保能覆盖最近的多次全量同步)
        // 这里的 100 可以根据你的表数量调整，如果表很多，建议调大
        List<new_SyncLog> rawLogs = newSyncLogRepository.findTop100ByOperationOrderBySyncTimeDesc("BATCH_SYNC");

        List<Map<String, Object>> result = new ArrayList<>();
        if (rawLogs == null || rawLogs.isEmpty()) {
            return result;
        }

        // 2. 聚合逻辑
        // 设定阈值：如果两条日志的时间间隔在 5秒 (5000ms) 以内，它们属于同一个“全量同步批次”
        long BATCH_THRESHOLD_MS = 5000;

        List<new_SyncLog> currentBatch = new ArrayList<>();
        new_SyncLog previousLog = null;

        for (new_SyncLog log : rawLogs) {
            if (previousLog == null) {
                // 第一条日志（也就是时间最新的那条），直接开始新批次
                currentBatch.add(log);
            } else {
                // 计算当前日志与上一条遍历到的日志的时间差
                // 注意：因为是倒序排列，previousLog 的时间 >= log 的时间
                long diff = Duration.between(log.getSyncTime(), previousLog.getSyncTime()).toMillis();

                if (diff < BATCH_THRESHOLD_MS) {
                    // 时间很近，属于同一批次，加入集合
                    currentBatch.add(log);
                } else {
                    // 时间间隔过大，说明上一批次结束了，结算上一批次
                    result.add(consolidateBatch(currentBatch));

                    // 开启新批次
                    currentBatch.clear();
                    currentBatch.add(log);
                }
            }
            previousLog = log;
        }

        // 3. 循环结束后，别忘了结算最后一个批次
        if (!currentBatch.isEmpty()) {
            result.add(consolidateBatch(currentBatch));
        }

        return result;
    }

    /**
     * 辅助方法：将一组日志合并成一个显示对象，并计算总耗时
     */
    private Map<String, Object> consolidateBatch(List<new_SyncLog> batchLogs) {
        if (batchLogs == null || batchLogs.isEmpty()) return new HashMap<>();

        // 1. 基础信息取第一条（因为列表是倒序的，第一条就是该批次最后执行的那张表，时间最新）
        new_SyncLog latestLog = batchLogs.get(0);

        // 2. 累加数据
        long totalDuration = 0;
        long successCount = 0;
        long failureCount = 0;

        for (new_SyncLog log : batchLogs) {
            // 累加耗时 (注意 null 处理)
            if (log.getSyncDuration() != null) {
                totalDuration += log.getSyncDuration();
            }

            // 累加成功/失败数
            if ("SUCCESS".equalsIgnoreCase(log.getStatus())) {
                successCount++;
            } else {
                failureCount++; // FAILED 或 CONFLICT 都算在非成功里
            }
        }

        // 3. 构造返回给前端的 Map
        Map<String, Object> taskStat = new HashMap<>();
        // 显示名称，标记为聚合后的全量同步
        taskStat.put("taskName", "BATCH_SYNC (Full)");

        // 显示最新时间
        taskStat.put("startTime", latestLog.getSyncTime());
        taskStat.put("endTime", latestLog.getSyncTime());

        // 这一批次包含几个表
        taskStat.put("entryCount", batchLogs.size());

        // 成功和失败的表数量
        taskStat.put("successCount", successCount);
        taskStat.put("failureCount", failureCount);

        // 计算批次成功率
        double rate = (successCount + failureCount) > 0 ? (successCount * 100.0 / (successCount + failureCount)) : 0.0;
        taskStat.put("successRate", String.format("%.2f%%", rate));

        // ★★★ 重点：这里返回的是总耗时 ★★★
        // 直接返回字符串格式 "xxx ms"，前端直接显示
        taskStat.put("averageDuration", totalDuration + "ms");

        return taskStat;
    }

    /**
     * 获取表级统计 (中间的大表格) - 保持不变
     */
    public Map<String, Object> getTableStats(String tableName) {
        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime now = LocalDateTime.now();

        List<new_SyncLog> tableLogs = newSyncLogRepository.findByTableNameAndSyncTypeInAndSyncTimeBetween(
                tableName, ALL_TASK_TYPES, todayStart, now);

        long totalRecords = tableLogs.stream().mapToLong(log -> extractRecordCount(log.getMessage())).sum();
        long successRecords = tableLogs.stream()
                .filter(log -> "SUCCESS".equalsIgnoreCase(log.getStatus()) || "成功".equals(log.getStatus()))
                .mapToLong(log -> extractRecordCount(log.getMessage())).sum();
        long failureRecords = totalRecords - successRecords;

        double successRate = totalRecords > 0 ? (successRecords * 100.0 / totalRecords) : 0.0;
        Long avgDuration = newSyncLogRepository.getAverageSyncDurationByTableAndTypes(
                tableName, ALL_TASK_TYPES, todayStart, now);

        String currentHealthStatus = "健康";

        if (!tableLogs.isEmpty()) {
            Optional<LocalDateTime> latestTimeOpt = tableLogs.stream()
                    .map(new_SyncLog::getSyncTime)
                    .max(LocalDateTime::compareTo);

            if (latestTimeOpt.isPresent()) {
                LocalDateTime latestTime = latestTimeOpt.get();
                boolean lastRunHasIssue = tableLogs.stream()
                        .filter(log -> log.getSyncTime().isAfter(latestTime.minusSeconds(1)))
                        .anyMatch(log -> {
                            String s = log.getStatus();
                            return "FAILED".equalsIgnoreCase(s) || "CONFLICT".equalsIgnoreCase(s) ||
                                    "失败".equals(s) || "冲突".equals(s);
                        });

                if (lastRunHasIssue) {
                    currentHealthStatus = "有异常";
                }
            }
        }

        Map<String, Object> stats = new HashMap<>();
        stats.put("tableName", tableName);
        stats.put("date", todayStart.toLocalDate().toString());
        stats.put("totalEntries", totalRecords);
        stats.put("successCount", successRecords);
        stats.put("failureCount", failureRecords);
        stats.put("successRate", String.format("%.2f%%", successRate));
        stats.put("averageDuration", avgDuration != null ? String.format("%dms", avgDuration) : "N/A");
        stats.put("currentHealthStatus", currentHealthStatus);

        return stats;
    }
}