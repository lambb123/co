package com.example.db_sync_system.service;

import com.example.db_sync_system.dto.CreateCourseRequest;
import com.example.db_sync_system.entity.Course;
import com.example.db_sync_system.repo.mysql.MysqlCourseRepository;
import com.example.db_sync_system.repo.oracle.OracleCourseRepository;
import com.example.db_sync_system.repo.sqlserver.SqlServerCourseRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.db_sync_system.dto.ConflictReportDTO;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.ArrayList;

@Service
public class CourseSyncService extends AbstractSyncService_final<Course, String> {

    @Autowired private MysqlCourseRepository mysqlRepo;
    @Autowired private OracleCourseRepository oracleRepo;
    @Autowired private SqlServerCourseRepository sqlserverRepo;

    @Autowired private new_LogService newLogService;

    @Override
    protected List<JpaRepository<Course, String>> getAllRepositories() {
        return Arrays.asList(mysqlRepo, oracleRepo, sqlserverRepo);
    }

    @Override
    protected JpaRepository<Course, String> getRepositoryByName(String dbName) {
        return switch (dbName.toLowerCase()) {
            case "mysql" -> mysqlRepo;
            case "oracle" -> oracleRepo;
            case "sqlserver" -> sqlserverRepo;
            default -> throw new IllegalArgumentException("Unknown DB: " + dbName);
        };
    }

    @Override
    protected String getEntityName() { return "Course"; }

    // 【新增】实现父类的 getId 方法
    @Override
    protected String getId(Course entity) {
        return entity.getCno();
    }

    @Override
    protected Course copyForSync(Course source) {
        Course target = new Course();
        BeanUtils.copyProperties(source, target);
        return target;
    }

    @Transactional
    public Course createCourse(Course course, String sourceDb) {
        long startTime = System.currentTimeMillis();
        String cno = course.getCno();
        if (getAllRepositories().stream().anyMatch(repo -> repo.existsById(cno))) {
            throw new RuntimeException("课程编号 " + cno + " 已存在！");
        }
        JpaRepository<Course, String> sourceRepo = getRepositoryByName(sourceDb);
        Course saved = sourceRepo.save(course);
        broadcastToOthers(saved, cno, sourceDb, "CREATE", startTime);
        return saved;
    }

    @Transactional
    public Course updateCourse(String cno, Course updated, String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<Course, String> sourceRepo = getRepositoryByName(sourceDb);
        Course course = sourceRepo.findById(cno).orElseThrow(() -> new RuntimeException("未找到课程: " + cno));
        BeanUtils.copyProperties(updated, course, "cno");
        Course saved = sourceRepo.save(course);
        broadcastToOthers(saved, cno, sourceDb, "UPDATE", startTime);
        return saved;
    }

    @Transactional
    public void deleteCourse(String cno, String sourceDb) {
        long startTime = System.currentTimeMillis();
        getRepositoryByName(sourceDb).deleteById(cno);
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            String targetDb = getDbNameByRepository(targetRepo);
            syncDeleteToDatabaseWithLog(targetRepo, targetDb, cno, "DELETE", startTime, sourceDb);
        });
    }

    @Transactional
    public List<ConflictReportDTO> syncAllCourses(String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<Course, String> sourceRepo = getRepositoryByName(sourceDb);
        List<Course> allCourses = sourceRepo.findAll();

        List<ConflictReportDTO> reports = new ArrayList<>();
        int successCount = 0;
        int conflictCount = 0;

        // 1. 常规同步与冲突检测
        for (Course course : allCourses) {
            String id = course.getCno();
            List<String> conflicts = broadcastToOthersReturningConflicts(course, id, sourceDb, "BATCH_SYNC", startTime);

            if (!conflicts.isEmpty()) {
                conflictCount++;
                sortDatabases(conflicts);
                // 收集详细数据
                Map<String, Object> dbData = collectDataFromAllDbs(id);
                reports.add(new ConflictReportDTO("Course", id, null, conflicts, dbData));
            } else {
                successCount++;
            }
        }

        long duration = System.currentTimeMillis() - startTime;
        String targetDbs = getTargetRepositories(sourceDb).stream()
                .map(this::getDbNameByRepository).collect(Collectors.joining(","));

        // 记录常规日志
        if (successCount > 0) {
            newLogService.logBatchOperation("BATCH_SYNC", "Course", sourceDb, targetDbs,
                    "SUCCESS", "批量同步成功部分", "system", duration, successCount);
        }
        if (conflictCount > 0) {
            newLogService.logBatchOperation("BATCH_SYNC", "Course", sourceDb, targetDbs,
                    "CONFLICT", "批量同步发现冲突", "system", duration, conflictCount);
        }
        if (allCourses.isEmpty()) {
            newLogService.logBatchOperation("BATCH_SYNC", "Course", sourceDb, targetDbs,
                    "SUCCESS", "批量同步完成(无数据)", "system", duration, 0);
        }

        // 2. 【新增】孤儿数据检测
        List<ConflictReportDTO> orphanReports = checkOrphanData(sourceDb, allCourses);
        if (!orphanReports.isEmpty()) {
            reports.addAll(orphanReports);

            // 记录日志：发现孤儿数据
            // 传入 orphanReports.size()，new_LogService 会自动处理 message 拼接
            newLogService.logBatchOperation("CHECK_ORPHANS", "Course", sourceDb, "Multiple",
                    "WARNING", "发现孤儿数据(源库缺失)", "system", 0L, orphanReports.size());
        }

        if (!reports.isEmpty()) {
            sendSyncConflictEmail("Course", reports);
        }
        return reports;
    }

    private List<String> broadcastToOthersReturningConflicts(Course sourceEntity, String id, String sourceDb, String opType, long startTime) {
        List<String> conflictDbs = new ArrayList<>();
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            Course copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            String status = syncToDatabaseWithLog(targetRepo, targetDb, id, copy, opType, startTime, sourceDb);
            if ("CONFLICT".equals(status)) {
                conflictDbs.add(targetDb);
            }
        });
        return conflictDbs;
    }

    private void broadcastToOthers(Course sourceEntity, String id, String sourceDb, String opType, long startTime) {
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            Course copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            syncToDatabaseWithLog(targetRepo, targetDb, id, copy, opType, startTime, sourceDb);
        });
    }

    public Course findByCno(String cno) { return mysqlRepo.findById(cno).orElse(null); }
    public List<Course> findAll() { return mysqlRepo.findAll(); }
    public List<Course> findByCname(String cname) { return mysqlRepo.findByCname(cname); }
    public List<Course> findByChours(Integer chours) { return mysqlRepo.findByChours(chours); }
    public List<Course> findByCnameContaining(String keyword) { return mysqlRepo.findByCnameContaining(keyword); }
    public List<Course> findByChoursRange(Integer min, Integer max) { return mysqlRepo.findByChoursBetween(min, max); }

    @Override
    protected String getDbNameByRepository(JpaRepository<Course, String> repo) {
        if (repo == mysqlRepo) return "mysql";
        if (repo == oracleRepo) return "oracle";
        if (repo == sqlserverRepo) return "sqlserver";
        return "unknown";
    }

    public Object[] getSyncStatistics() { return newLogService.getSyncStatistics(); }
    public Object[] getTableStatistics() { return newLogService.getTableStatistics("Course"); }
    public Double getCourseSyncSuccessRate() { return newLogService.getSuccessRate("Course", java.time.LocalDateTime.now().minusDays(7), java.time.LocalDateTime.now()); }
    public Long getCourseAverageSyncDuration() { return newLogService.getAverageSyncDuration("Course"); }

    @Transactional
    public Course createCourseWithRequest(CreateCourseRequest request) {
        return createCourse(request.getCourse(), request.getSourceDb());
    }

    @Transactional
    public void batchCreateCourses(List<Course> courses, String sourceDb) {
        long startTime = System.currentTimeMillis();
        courses.forEach(course -> createCourse(course, sourceDb));
        long duration = System.currentTimeMillis() - startTime;
        newLogService.logBatchOperation("BATCH_CREATE", "Course", sourceDb, "ALL", "SUCCESS", "批量创建完成", "system", duration, courses.size());
    }

    public String checkConsistency(String courseCno) {
        StringBuilder result = new StringBuilder();
        result.append("课程数据一致性检查 - 编号: ").append(courseCno).append("\n");
        List<JpaRepository<Course, String>> repositories = getAllRepositories();
        Course first = null;
        boolean consistent = true;
        for (JpaRepository<Course, String> repo : repositories) {
            Optional<Course> opt = repo.findById(courseCno);
            String dbName = getDbNameByRepository(repo);
            if (opt.isPresent()) {
                Course c = opt.get();
                result.append(dbName).append(": 存在 - ").append(c.getCname()).append("\n");
                if (first == null) first = c;
                else if (!first.getCname().equals(c.getCname()) || !first.getChours().equals(c.getChours())) {
                    consistent = false;
                    result.append("警告: 数据不一致！\n");
                }
            } else {
                result.append(dbName).append(": 未找到\n");
                consistent = false;
            }
        }
        result.append("总体结果: ").append(consistent ? "数据一致" : "数据不一致");
        return result.toString();
    }

    @Transactional
    public void resolveConflict(String cno, String chosenDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<Course, String> winnerRepo = getRepositoryByName(chosenDb);
        Course winnerEntity = winnerRepo.findById(cno)
                .orElseThrow(() -> new RuntimeException("在 " + chosenDb + " 中找不到该记录，无法作为解决冲突的依据"));

        getTargetRepositories(chosenDb).forEach(targetRepo -> {
            Course copy = copyForSync(winnerEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            syncToDatabaseWithLog(targetRepo, targetDb, cno, copy, "UPDATE", startTime, chosenDb);
        });

        newLogService.logSuccess("RESOLVE_CONFLICT", "Course", cno, chosenDb, "ALL",
                "用户手动解决冲突，以 " + chosenDb + " 为准", "user", 0L);
    }
}