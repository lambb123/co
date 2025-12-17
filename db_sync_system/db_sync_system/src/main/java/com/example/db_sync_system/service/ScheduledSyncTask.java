package com.example.db_sync_system.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class ScheduledSyncTask {

    @Autowired private StudentSyncService studentSyncService;
    @Autowired private TeacherSyncService teacherSyncService;
    @Autowired private CourseSyncService courseSyncService;
    @Autowired private TCSyncService tcSyncService;
    @Autowired private SCSyncService scSyncService;
    @Autowired private ScheduledSyncStatsService statsService;

    @Value("${schedule.sync.daily:0 0 2 * * ?}")
    private String dailyCron;

    @Value("${schedule.sync.hourly:0 0 */1 * * ?}")
    private String hourlyCron;

    @Value("${schedule.sync.enabled:true}")
    private boolean enabled;

    /**
     * 每日全量同步 - 增强统计记录
     */
    @Scheduled(cron = "${schedule.sync.daily}")
    public void dailyFullSync() {
        if (!enabled) return;

        String taskId = UUID.randomUUID().toString();
        LocalDateTime startTime = LocalDateTime.now();

        try {
            System.out.println("开始每日全量同步任务: " + startTime);

            // 执行同步
            syncTableWithStats("Student", studentSyncService, "mysql", taskId);
            syncTableWithStats("Teacher", teacherSyncService, "mysql", taskId);
            syncTableWithStats("Course", courseSyncService, "mysql", taskId);
            syncTableWithStats("TC", tcSyncService, "mysql", taskId);
            syncTableWithStats("SC", scSyncService, "mysql", taskId);

            LocalDateTime endTime = LocalDateTime.now();
            long duration = java.time.Duration.between(startTime, endTime).toMillis();

            System.out.println("每日全量同步完成，耗时: " + duration + "ms");

        } catch (Exception e) {
            System.err.println("每日同步失败: " + e.getMessage());
        }
    }

    /**
     * 带统计的表同步方法
     */
    private <T, ID> void syncTableWithStats(String tableName, AbstractSyncService_final<T, ID> syncService,
                                            String sourceDb, String taskId) {
        LocalDateTime tableStartTime = LocalDateTime.now();

        try {
            // 使用反射调用同步方法
            java.lang.reflect.Method syncMethod = syncService.getClass().getMethod("syncAll" + tableName + "s", String.class);
            syncMethod.invoke(syncService, sourceDb);

            LocalDateTime tableEndTime = LocalDateTime.now();
            long duration = java.time.Duration.between(tableStartTime, tableEndTime).toMillis();

            System.out.println(tableName + " 表同步完成，耗时: " + duration + "ms");

        } catch (Exception e) {
            System.err.println(tableName + " 表同步失败: " + e.getMessage());
        }
    }

    /**
     * 每小时增量同步 - 使用配置中的cron表达式
     */
    @Scheduled(cron = "${schedule.sync.hourly}")
    public void hourlyIncrementalSync() {
        if (!enabled) return;

        try {
            // 这里可以实现增量同步逻辑
            System.out.println("每小时增量同步执行: " + LocalDateTime.now());
        } catch (Exception e) {
            System.err.println("增量同步失败: " + e.getMessage());
        }
    }
}
