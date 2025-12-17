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

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CourseSyncService extends AbstractSyncService_final<Course, String> {

    @Autowired private MysqlCourseRepository mysqlRepo;
    @Autowired private OracleCourseRepository oracleRepo;
    @Autowired private SqlServerCourseRepository sqlserverRepo;

    // 注入日志服务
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

    @Override
    protected Course copyForSync(Course source) {
        Course target = new Course();
        BeanUtils.copyProperties(source, target);
        return target;
    }

    // -----------------------------------------------------
    // 核心业务方法 (已精简)
    // -----------------------------------------------------

    @Transactional
    public Course createCourse(Course course, String sourceDb) {
        long startTime = System.currentTimeMillis();
        String cno = course.getCno();

        // 1. 唯一性校验
        if (getAllRepositories().stream().anyMatch(repo -> repo.existsById(cno))) {
            throw new RuntimeException("课程编号 " + cno + " 已存在！");
        }

        // 2. 源库保存
        JpaRepository<Course, String> sourceRepo = getRepositoryByName(sourceDb);
        Course saved = sourceRepo.save(course);

        // 3. 广播同步
        broadcastToOthers(saved, cno, sourceDb, "CREATE", startTime);

        return saved;
    }

    @Transactional
    public Course updateCourse(String cno, Course updated, String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<Course, String> sourceRepo = getRepositoryByName(sourceDb);

        Course course = sourceRepo.findById(cno)
                .orElseThrow(() -> new RuntimeException("未找到课程: " + cno));

        // 更新字段 (忽略主键)
        BeanUtils.copyProperties(updated, course, "cno");
        Course saved = sourceRepo.save(course);

        // 广播同步
        broadcastToOthers(saved, cno, sourceDb, "UPDATE", startTime);

        return saved;
    }

    @Transactional
    public void deleteCourse(String cno, String sourceDb) {
        long startTime = System.currentTimeMillis();

        // 源库删除
        getRepositoryByName(sourceDb).deleteById(cno);

        // 广播删除
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            String targetDb = getDbNameByRepository(targetRepo);
            deleteFromDatabaseWithLog(targetDb, cno, "DELETE", startTime);
        });
    }

    @Transactional
    public void syncAllCourses(String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<Course, String> sourceRepo = getRepositoryByName(sourceDb);
        List<Course> allCourses = sourceRepo.findAll();

        for (Course course : allCourses) {
            broadcastToOthers(course, course.getCno(), sourceDb, "BATCH_SYNC", startTime);
        }

        // 记录批量日志
        long duration = System.currentTimeMillis() - startTime;
        String targetDbs = getTargetRepositories(sourceDb).stream()
                .map(this::getDbNameByRepository).collect(Collectors.joining(","));

        newLogService.logBatchOperation("BATCH_SYNC", "Course", sourceDb,
                targetDbs, "SUCCESS", "批量同步完成", "system",
                duration, allCourses.size());
    }

    // -----------------------------------------------------
    // 【私有辅助方法】广播逻辑
    // -----------------------------------------------------
    private void broadcastToOthers(Course sourceEntity, String id, String sourceDb, String opType, long startTime) {
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            Course copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            syncToDatabaseWithLog(targetDb, id, copy, opType, startTime);
        });
    }

    // -----------------------------------------------------
    // 查询方法 (改用 JPA 原生查询，大幅提升性能)
    // -----------------------------------------------------

    public Course findByCno(String cno) { return mysqlRepo.findById(cno).orElse(null); }
    public List<Course> findAll() { return mysqlRepo.findAll(); }

    // 直接调用 Repository 接口方法
    public List<Course> findByCname(String cname) { return mysqlRepo.findByCname(cname); }
    public List<Course> findByChours(Integer chours) { return mysqlRepo.findByChours(chours); }
    public List<Course> findByCnameContaining(String keyword) { return mysqlRepo.findByCnameContaining(keyword); }
    public List<Course> findByChoursRange(Integer min, Integer max) { return mysqlRepo.findByChoursBetween(min, max); }

    // -----------------------------------------------------
    // 辅助与统计 (保持原样或精简)
    // -----------------------------------------------------

    private String getDbNameByRepository(JpaRepository<Course, String> repo) {
        if (repo == mysqlRepo) return "mysql";
        if (repo == oracleRepo) return "oracle";
        if (repo == sqlserverRepo) return "sqlserver";
        return "unknown";
    }

    public Object[] getSyncStatistics() { return newLogService.getSyncStatistics(); }
    public Object[] getTableStatistics() { return newLogService.getTableStatistics("Course"); }
    public Double getCourseSyncSuccessRate() {
        return newLogService.getSuccessRate("Course", java.time.LocalDateTime.now().minusDays(7), java.time.LocalDateTime.now());
    }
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

    // 一致性检查逻辑较复杂，建议保留原样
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
}