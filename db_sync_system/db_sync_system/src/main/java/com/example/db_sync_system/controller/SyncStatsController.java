package com.example.db_sync_system.controller;

import com.example.db_sync_system.service.ScheduledSyncStatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sync-stats")
public class SyncStatsController {

    @Autowired
    private ScheduledSyncStatsService statsService;

    /**
     * 获取今日定时任务统计概览
     */
    @GetMapping("/today")
    public Map<String, Object> getTodayStats() {
        return statsService.getTodayStats();
    }

    /**
     * 获取每次定时任务的详细执行统计
     */
    @GetMapping("/task-executions")
    public List<Map<String, Object>> getTaskExecutions() {
        return statsService.getTaskExecutions();
    }

    /**
     * 获取指定表的定时任务统计
     */
    @GetMapping("/table/{tableName}")
    public Map<String, Object> getTableStats(@PathVariable String tableName) {
        return statsService.getTableStats(tableName);
    }

    /**
     * 获取所有表的定时任务统计
     */
    @GetMapping("/tables")
    public List<Map<String, Object>> getAllTablesStats() {
        String[] tables = {"Student", "Teacher", "Course", "TC", "SC"};
        List<Map<String, Object>> result = new ArrayList<>();
        for (String table : tables) {
            result.add(statsService.getTableStats(table));
        }
        return result;
    }
}
