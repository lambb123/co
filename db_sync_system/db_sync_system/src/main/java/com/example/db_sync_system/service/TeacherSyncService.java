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
import com.example.db_sync_system.dto.ConflictReportDTO;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.ArrayList;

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

    // 【新增】实现父类的 getId 方法
    @Override
    protected String getId(Teacher entity) {
        return entity.getTno();
    }

    @Override
    protected Teacher copyForSync(Teacher source) {
        Teacher target = new Teacher();
        BeanUtils.copyProperties(source, target);
        return target;
    }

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
        Teacher teacher = sourceRepo.findById(tno).orElseThrow(() -> new RuntimeException("未找到教师: " + tno));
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
            syncDeleteToDatabaseWithLog(targetRepo, targetDb, tno, "DELETE", startTime, sourceDb);
        });
    }

    @Transactional
    public List<ConflictReportDTO> syncAllTeachers(String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<Teacher, String> sourceRepo = getRepositoryByName(sourceDb);
        List<Teacher> allTeachers = sourceRepo.findAll();

        List<ConflictReportDTO> reports = new ArrayList<>();
        int successCount = 0;
        int conflictCount = 0;

        // 1. 常规同步与冲突检测
        for (Teacher teacher : allTeachers) {
            String id = teacher.getTno();
            List<String> conflicts = broadcastToOthersReturningConflicts(teacher, id, sourceDb, "BATCH_SYNC", startTime);

            if (!conflicts.isEmpty()) {
                conflictCount++;
                sortDatabases(conflicts);
                // 收集详细数据
                Map<String, Object> dbData = collectDataFromAllDbs(id);
                reports.add(new ConflictReportDTO("Teacher", id, null, conflicts, dbData));
            } else {
                successCount++;
            }
        }

        long duration = System.currentTimeMillis() - startTime;
        String targetDbs = getTargetRepositories(sourceDb).stream()
                .map(this::getDbNameByRepository).collect(Collectors.joining(","));

        // 记录常规日志
        if (successCount > 0) {
            newLogService.logBatchOperation("BATCH_SYNC", "Teacher", sourceDb, targetDbs,
                    "SUCCESS", "批量同步成功部分", "system", duration, successCount);
        }
        if (conflictCount > 0) {
            newLogService.logBatchOperation("BATCH_SYNC", "Teacher", sourceDb, targetDbs,
                    "CONFLICT", "批量同步发现冲突", "system", duration, conflictCount);
        }
        if (allTeachers.isEmpty()) {
            newLogService.logBatchOperation("BATCH_SYNC", "Teacher", sourceDb, targetDbs,
                    "SUCCESS", "批量同步完成(无数据)", "system", duration, 0);
        }

        // 2. 【新增】孤儿数据检测
        List<ConflictReportDTO> orphanReports = checkOrphanData(sourceDb, allTeachers);
        if (!orphanReports.isEmpty()) {
            reports.addAll(orphanReports);

            // 记录日志：发现孤儿数据
            newLogService.logBatchOperation("CHECK_ORPHANS", "Teacher", sourceDb, "Multiple",
                    "WARNING", "发现孤儿数据(源库缺失)", "system", 0L, orphanReports.size());
        }

        if (!reports.isEmpty()) {
            sendSyncConflictEmail("Teacher", reports);
        }
        return reports;
    }

    private List<String> broadcastToOthersReturningConflicts(Teacher sourceEntity, String id, String sourceDb, String opType, long startTime) {
        List<String> conflictDbs = new ArrayList<>();
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            Teacher copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            String status = syncToDatabaseWithLog(targetRepo, targetDb, id, copy, opType, startTime, sourceDb);
            if ("CONFLICT".equals(status)) {
                conflictDbs.add(targetDb);
            }
        });
        return conflictDbs;
    }

    private void broadcastToOthers(Teacher sourceEntity, String id, String sourceDb, String opType, long startTime) {
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            Teacher copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            syncToDatabaseWithLog(targetRepo, targetDb, id, copy, opType, startTime, sourceDb);
        });
    }

    public Teacher findByTno(String tno) { return mysqlRepo.findById(tno).orElse(null); }
    public List<Teacher> findAll() { return mysqlRepo.findAll(); }
    public List<Teacher> findByTname(String tname) { return mysqlRepo.findByTname(tname); }
    public List<Teacher> findByTdept(String tdept) { return mysqlRepo.findByTdept(tdept); }
    public List<Teacher> findByTsex(String tsex) { return mysqlRepo.findByTsex(tsex); }
    public List<Teacher> findByTtitle(String ttitle) { return mysqlRepo.findByTtitle(ttitle); }
    public List<Teacher> findBySalaryRange(BigDecimal min, BigDecimal max) { return mysqlRepo.findByTsalaryBetween(min, max); }

    @Override
    protected String getDbNameByRepository(JpaRepository<Teacher, String> repo) {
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

    @Transactional
    public void resolveConflict(String tno, String chosenDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<Teacher, String> winnerRepo = getRepositoryByName(chosenDb);
        Teacher winnerEntity = winnerRepo.findById(tno)
                .orElseThrow(() -> new RuntimeException("在 " + chosenDb + " 中找不到该记录，无法作为解决冲突的依据"));

        getTargetRepositories(chosenDb).forEach(targetRepo -> {
            Teacher copy = copyForSync(winnerEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            syncToDatabaseWithLog(targetRepo, targetDb, tno, copy, "UPDATE", startTime, chosenDb);
        });

        newLogService.logSuccess("RESOLVE_CONFLICT", "Teacher", tno, chosenDb, "ALL",
                "用户手动解决冲突，以 " + chosenDb + " 为准", "user", 0L);
    }
}