package com.example.db_sync_system.service;

import com.example.db_sync_system.dto.CreateTeacherRequest;
import com.example.db_sync_system.entity.Teacher;
import com.example.db_sync_system.repo.mysql.MysqlTeacherRepository;
import com.example.db_sync_system.repo.oracle.OracleTeacherRepository;
import com.example.db_sync_system.repo.sqlserver.SqlServerTeacherRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class TeacherSyncService extends AbstractSyncService_final<Teacher, String> {

    @Autowired private MysqlTeacherRepository mysqlRepo;
    @Autowired private OracleTeacherRepository oracleRepo;
    @Autowired private SqlServerTeacherRepository sqlserverRepo;

    @Autowired private new_LogService newLogService;

    @Override
    protected List<JpaRepository<Teacher, String>> getAllRepositories() {
        return Arrays.asList(mysqlRepo, oracleRepo, sqlserverRepo);
    }

    @Override
    protected JpaRepository<Teacher, String> getRepositoryByName(String dbName) {
        return switch (dbName.toLowerCase()) {
            case "mysql" -> mysqlRepo;
            case "oracle" -> oracleRepo;
            case "sqlserver" -> sqlserverRepo;
            default -> throw new IllegalArgumentException("Unknown DB: " + dbName);
        };
    }

    @Override
    protected String getEntityName() { return "Teacher"; }

    @Override
    protected Teacher copyForSync(Teacher source) {
        Teacher target = new Teacher();
        BeanUtils.copyProperties(source, target);
        return target;
    }

    // -----------------------------------------------------
    // 核心业务方法 (已精简)
    // -----------------------------------------------------

    @Transactional
    public Teacher createTeacher(Teacher teacher, String sourceDb) {
        long startTime = System.currentTimeMillis();
        String tno = teacher.getTno();

        if (getAllRepositories().stream().anyMatch(repo -> repo.existsById(tno))) {
            throw new RuntimeException("教师编号 " + tno + " 已存在！");
        }

        JpaRepository<Teacher, String> sourceRepo = getRepositoryByName(sourceDb);
        Teacher saved = sourceRepo.save(teacher);

        broadcastToOthers(saved, tno, sourceDb, "CREATE", startTime);

        return saved;
    }

    @Transactional
    public Teacher updateTeacher(String tno, Teacher updated, String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<Teacher, String> sourceRepo = getRepositoryByName(sourceDb);

        Teacher teacher = sourceRepo.findById(tno)
                .orElseThrow(() -> new RuntimeException("未找到教师: " + tno));

        BeanUtils.copyProperties(updated, teacher, "tno");
        Teacher saved = sourceRepo.save(teacher);

        broadcastToOthers(saved, tno, sourceDb, "UPDATE", startTime);

        return saved;
    }

    @Transactional
    public void deleteTeacher(String tno, String sourceDb) {
        long startTime = System.currentTimeMillis();
        getRepositoryByName(sourceDb).deleteById(tno);

        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            String targetDb = getDbNameByRepository(targetRepo);
            deleteFromDatabaseWithLog(targetDb, tno, "DELETE", startTime);
        });
    }

    @Transactional
    public void syncAllTeachers(String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<Teacher, String> sourceRepo = getRepositoryByName(sourceDb);
        List<Teacher> allTeachers = sourceRepo.findAll();

        for (Teacher teacher : allTeachers) {
            broadcastToOthers(teacher, teacher.getTno(), sourceDb, "BATCH_SYNC", startTime);
        }

        long duration = System.currentTimeMillis() - startTime;
        String targetDbs = getTargetRepositories(sourceDb).stream()
                .map(this::getDbNameByRepository).collect(Collectors.joining(","));

        newLogService.logBatchOperation("BATCH_SYNC", "Teacher", sourceDb,
                targetDbs, "SUCCESS", "批量同步完成", "system",
                duration, allTeachers.size());
    }

    // -----------------------------------------------------
    // 【私有辅助方法】广播逻辑
    // -----------------------------------------------------
    private void broadcastToOthers(Teacher sourceEntity, String id, String sourceDb, String opType, long startTime) {
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            Teacher copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            syncToDatabaseWithLog(targetDb, id, copy, opType, startTime);
        });
    }

    // -----------------------------------------------------
    // 查询方法 (改用 JPA 原生查询)
    // -----------------------------------------------------

    public Teacher findByTno(String tno) { return mysqlRepo.findById(tno).orElse(null); }
    public List<Teacher> findAll() { return mysqlRepo.findAll(); }

    public List<Teacher> findByTname(String tname) { return mysqlRepo.findByTname(tname); }
    public List<Teacher> findByTdept(String tdept) { return mysqlRepo.findByTdept(tdept); }
    public List<Teacher> findByTsex(String tsex) { return mysqlRepo.findByTsex(tsex); }
    public List<Teacher> findByTtitle(String ttitle) { return mysqlRepo.findByTtitle(ttitle); }
    public List<Teacher> findBySalaryRange(BigDecimal min, BigDecimal max) { return mysqlRepo.findByTsalaryBetween(min, max); }

    // -----------------------------------------------------
    // 辅助与统计
    // -----------------------------------------------------

    private String getDbNameByRepository(JpaRepository<Teacher, String> repo) {
        if (repo == mysqlRepo) return "mysql";
        if (repo == oracleRepo) return "oracle";
        if (repo == sqlserverRepo) return "sqlserver";
        return "unknown";
    }

    public Object[] getSyncStatistics() { return newLogService.getSyncStatistics(); }
    public Object[] getTableStatistics() { return newLogService.getTableStatistics("Teacher"); }
    public Double getTeacherSyncSuccessRate() {
        return newLogService.getSuccessRate("Teacher", java.time.LocalDateTime.now().minusDays(7), java.time.LocalDateTime.now());
    }
    public Long getTeacherAverageSyncDuration() { return newLogService.getAverageSyncDuration("Teacher"); }

    @Transactional
    public Teacher createTeacherWithRequest(CreateTeacherRequest request) {
        return createTeacher(request.getTeacher(), request.getSourceDb());
    }

    public String checkConsistency(String tno) {
        // 保留原有的详细检查逻辑
        StringBuilder result = new StringBuilder();
        result.append("教师数据一致性检查 - 编号: ").append(tno).append("\n");
        List<JpaRepository<Teacher, String>> repositories = getAllRepositories();
        Teacher first = null;
        boolean consistent = true;

        for (JpaRepository<Teacher, String> repo : repositories) {
            Optional<Teacher> opt = repo.findById(tno);
            String dbName = getDbNameByRepository(repo);

            if (opt.isPresent()) {
                Teacher t = opt.get();
                result.append(dbName).append(": 存在 - ").append(t.getTname()).append("\n");
                if (first == null) first = t;
                else if (!first.getTname().equals(t.getTname()) || !first.getTsalary().equals(t.getTsalary())) {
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