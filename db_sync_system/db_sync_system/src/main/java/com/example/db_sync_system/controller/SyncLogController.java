package com.example.db_sync_system.controller;

import com.example.db_sync_system.entity.SyncLog;
import com.example.db_sync_system.service.LogService;
import com.example.db_sync_system.service.QuestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sync")
@CrossOrigin(origins = "http://localhost:5173")
public class SyncLogController {

    @Autowired
    private LogService logService;

    @Autowired
    private QuestionService questionService;

    // 获取最近的同步日志
    @GetMapping("/logs")
    public ResponseEntity<List<SyncLog>> getRecentLogs() {
        try {
            List<SyncLog> logs = logService.getRecentLogs();
            return ResponseEntity.ok(logs);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    // 根据状态获取日志
    @GetMapping("/logs/status/{status}")
    public ResponseEntity<List<SyncLog>> getLogsByStatus(@PathVariable String status) {
        try {
            List<SyncLog> logs = logService.getLogsByStatus(status);
            return ResponseEntity.ok(logs);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    // 获取同步统计
    @GetMapping("/statistics")
    public ResponseEntity<Object[]> getSyncStatistics() {
        try {
            Object[] statistics = questionService.getSyncStatistics();
            return ResponseEntity.ok(statistics);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    // 手动触发批量同步
    @PostMapping("/batch")
    public ResponseEntity<Void> triggerBatchSync(@RequestParam String sourceDb) {
        try {
            questionService.syncAllQuestions(sourceDb);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}