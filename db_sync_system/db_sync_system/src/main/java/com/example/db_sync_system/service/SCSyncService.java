package com.example.db_sync_system.service;

import com.example.db_sync_system.dto.CreateSCRequest;
import com.example.db_sync_system.entity.Course;
import com.example.db_sync_system.entity.SC;
import com.example.db_sync_system.entity.SCId;
import com.example.db_sync_system.entity.Student;
import com.example.db_sync_system.repo.mysql.MysqlSCRepository;
import com.example.db_sync_system.repo.oracle.OracleSCRepository;
import com.example.db_sync_system.repo.sqlserver.SqlServerSCRepository;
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
public class SCSyncService extends AbstractSyncService_final<SC, SCId> {

    @Autowired private MysqlSCRepository mysqlRepo;
    @Autowired private OracleSCRepository oracleRepo;
    @Autowired private SqlServerSCRepository sqlserverRepo;

    @Autowired private new_LogService newLogService;

    @Override
    protected List<JpaRepository<SC, SCId>> getAllRepositories() {
        return Arrays.asList(mysqlRepo, oracleRepo, sqlserverRepo);
    }

    @Override
    protected JpaRepository<SC, SCId> getRepositoryByName(String dbName) {
        return switch (dbName.toLowerCase().trim()) {
            case "mysql" -> mysqlRepo;
            case "oracle" -> oracleRepo;
            case "sqlserver" -> sqlserverRepo;
            default -> throw new IllegalArgumentException("Unknown database name: " + dbName);
        };
    }

    @Override
    protected String getEntityName() { return "SC"; }

    // 【新增】实现父类的 getId 方法
    @Override
    protected SCId getId(SC entity) {
        // 构建复合主键对象
        return new SCId(entity.getStudent().getSno(), entity.getCourse().getCno());
    }

    @Override
    protected SC copyForSync(SC source) {
        SC target = new SC();
        target.setGrade(source.getGrade());
        if (source.getStudent() != null) {
            Student cleanStudent = new Student();
            cleanStudent.setSno(source.getStudent().getSno());
            target.setStudent(cleanStudent);
        }
        if (source.getCourse() != null) {
            Course cleanCourse = new Course();
            cleanCourse.setCno(source.getCourse().getCno());
            target.setCourse(cleanCourse);
        }
        return target;
    }

    @Transactional
    public SC createSC(SC sc, String sourceDb) {
        long startTime = System.currentTimeMillis();
        if (sc.getStudent() == null || sc.getCourse() == null) {
            throw new IllegalArgumentException("必须指定学生(sno)和课程(cno)");
        }
        SCId id = new SCId(sc.getStudent().getSno(), sc.getCourse().getCno());
        if (getAllRepositories().stream().anyMatch(repo -> repo.existsById(id))) {
            throw new RuntimeException("该学生已选修该课程，无需重复添加！");
        }
        JpaRepository<SC, SCId> sourceRepo = getRepositoryByName(sourceDb);
        SC saved = sourceRepo.save(sc);
        broadcastToOthers(saved, id, sourceDb, "CREATE", startTime);
        return saved;
    }

    @Transactional
    public SC updateSC(String sno, String cno, BigDecimal newGrade, String sourceDb) {
        long startTime = System.currentTimeMillis();
        SCId id = new SCId(sno, cno);
        JpaRepository<SC, SCId> sourceRepo = getRepositoryByName(sourceDb);
        SC sc = sourceRepo.findById(id).orElseThrow(() -> new RuntimeException("未找到选课记录: Sno=" + sno + ", Cno=" + cno));
        sc.setGrade(newGrade);
        SC saved = sourceRepo.save(sc);
        broadcastToOthers(saved, id, sourceDb, "UPDATE", startTime);
        return saved;
    }

    @Transactional
    public void deleteSC(String sno, String cno, String sourceDb) {
        long startTime = System.currentTimeMillis();
        SCId id = new SCId(sno, cno);
        getRepositoryByName(sourceDb).deleteById(id);
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            String targetDb = getDbNameByRepository(targetRepo);
            syncDeleteToDatabaseWithLog(targetRepo, targetDb, id, "DELETE", startTime, sourceDb);
        });
    }

    @Transactional
    public List<ConflictReportDTO> syncAllSC(String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<SC, SCId> sourceRepo = getRepositoryByName(sourceDb);
        List<SC> allRecords = sourceRepo.findAll();

        List<ConflictReportDTO> reports = new ArrayList<>();
        int successCount = 0;
        int conflictCount = 0;

        // 1. 常规同步与冲突检测
        for (SC sc : allRecords) {
            SCId id = new SCId(sc.getStudent().getSno(), sc.getCourse().getCno());
            List<String> conflicts = broadcastToOthersReturningConflicts(sc, id, sourceDb, "BATCH_SYNC", startTime);

            if (!conflicts.isEmpty()) {
                conflictCount++;
                sortDatabases(conflicts);
                // 收集详细数据
                Map<String, Object> dbData = collectDataFromAllDbs(id);
                // 注意：SC表有两个ID (Sno, Cno)
                reports.add(new ConflictReportDTO("SC", id.getStudent(), id.getCourse(), conflicts, dbData));
            } else {
                successCount++;
            }
        }

        long duration = System.currentTimeMillis() - startTime;
        String targetDbs = getTargetRepositories(sourceDb).stream()
                .map(this::getDbNameByRepository).collect(Collectors.joining(","));

        // 记录常规日志
        if (successCount > 0) {
            newLogService.logBatchOperation("BATCH_SYNC", "SC", sourceDb, targetDbs, "SUCCESS", "批量同步成功部分", "system", duration, successCount);
        }
        if (conflictCount > 0) {
            newLogService.logBatchOperation("BATCH_SYNC", "SC", sourceDb, targetDbs, "CONFLICT", "批量同步发现冲突", "system", duration, conflictCount);
        }
        if (allRecords.isEmpty()) {
            newLogService.logBatchOperation("BATCH_SYNC", "SC", sourceDb, targetDbs, "SUCCESS", "批量同步完成(无数据)", "system", duration, 0);
        }

        // 2. 【新增】孤儿数据检测
        // 父类的 checkOrphanData 默认将 ID 转为 String，对于复合主键，这可能产生类似 "com.example.SCId@123" 的字符串
        // 但我们在 checkOrphanData 里写的是 id.toString()。
        // 为了显示友好，我们最好重写 SCId 的 toString()，或者在这里手动处理孤儿数据逻辑。
        // 鉴于父类已经有了 checkOrphanData，我们直接调用它。
        // **前提：确保您的 checkOrphanData 在 AbstractSyncService_final 中已被更新为支持泛型 ID 处理逻辑**

        // 由于父类是通用的，它会将 SCId.toString() 作为 ConflictReportDTO 的 id1，id2 为 null。
        // 这对于复合主键表来说，前端展示会有点丑（显示一个对象地址或不友好的字符串）。
        // 不过，我们可以先生成父类的报告，然后再修正它，或者...

        // 更优雅的做法：不直接用父类的 checkOrphanData，而是自己写一段适配复合主键的逻辑。
        // 但为了代码复用，我们先复用父类，并在前端或后续处理 toString 问题。
        // *建议*：在 SCId.java 中重写 toString() 返回 "Sno-Cno" 格式。

        // 这里直接复用父类逻辑：
        List<ConflictReportDTO> orphanReports = checkOrphanData(sourceDb, allRecords);

        // 修正复合主键的 ID 显示问题 (因为父类默认把 id2 设为 null)
        for (ConflictReportDTO report : orphanReports) {
            // 尝试解析 SCId 的 toString() 或者从 dbData 里拿实体重新获取 ID
            // 这里最稳妥的是从 dbData 里的 targetDb 实体中拿
            for (Object entityObj : report.getDbData().values()) {
                if (entityObj instanceof SC) {
                    SC orphanEntity = (SC) entityObj;
                    report.setId1(orphanEntity.getStudent().getSno());
                    report.setId2(orphanEntity.getCourse().getCno()); // 补全 id2
                    break;
                }
            }
        }

        if (!orphanReports.isEmpty()) {
            reports.addAll(orphanReports);
            newLogService.logBatchOperation("CHECK_ORPHANS", "SC", sourceDb, "Multiple",
                    "WARNING", "发现孤儿数据(源库缺失)", "system", 0L, orphanReports.size());
        }

        if (!reports.isEmpty()) {
            sendSyncConflictEmail("SC", reports);
        }
        return reports;
    }

    private List<String> broadcastToOthersReturningConflicts(SC sourceEntity, SCId id, String sourceDb, String opType, long startTime) {
        List<String> conflictDbs = new ArrayList<>();
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            SC copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            String status = syncToDatabaseWithLog(targetRepo, targetDb, id, copy, opType, startTime, sourceDb);
            if ("CONFLICT".equals(status)) {
                conflictDbs.add(targetDb);
            }
        });
        return conflictDbs;
    }

    private void broadcastToOthers(SC sourceEntity, SCId id, String sourceDb, String opType, long startTime) {
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            SC copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            syncToDatabaseWithLog(targetRepo, targetDb, id, copy, opType, startTime, sourceDb);
        });
    }

    public List<SC> findAll() { return mysqlRepo.findAll(); }
    public SC findById(String sno, String cno) { return mysqlRepo.findById(new SCId(sno, cno)).orElse(null); }
    public List<SC> findByStudentSno(String sno) { return mysqlRepo.findByStudentSno(sno); }
    public List<SC> findByCourseCno(String cno) { return mysqlRepo.findByCourseCno(cno); }

    @Transactional
    public SC createSCWithRequest(CreateSCRequest request) {
        return createSC(request.getSC(), request.getSourceDb());
    }

    @Override
    protected String getDbNameByRepository(JpaRepository<SC, SCId> repo) {
        if (repo == mysqlRepo) return "mysql";
        if (repo == oracleRepo) return "oracle";
        if (repo == sqlserverRepo) return "sqlserver";
        return "unknown";
    }

    public Object[] getSyncStatistics() { return newLogService.getSyncStatistics(); }
    public Object[] getTableStatistics() { return newLogService.getTableStatistics("SC"); }
    public Double getSCSyncSuccessRate() { return newLogService.getSuccessRate("SC", java.time.LocalDateTime.now().minusDays(7), java.time.LocalDateTime.now()); }

    public String checkConsistency(String sno, String cno) {
        // ... (保持原样)
        StringBuilder result = new StringBuilder();
        result.append("SC数据一致性检查 - Sno:").append(sno).append(", Cno:").append(cno).append("\n");
        SCId id = new SCId(sno, cno);
        List<JpaRepository<SC, SCId>> repositories = getAllRepositories();
        SC first = null;
        boolean consistent = true;
        for (JpaRepository<SC, SCId> repo : repositories) {
            Optional<SC> opt = repo.findById(id);
            String dbName = getDbNameByRepository(repo);
            if (opt.isPresent()) {
                SC sc = opt.get();
                result.append(dbName).append(": 存在 - Grade: ").append(sc.getGrade()).append("\n");
                if (first == null) first = sc;
                else {
                    boolean gradeEqual = (first.getGrade() == null && sc.getGrade() == null) || (first.getGrade() != null && sc.getGrade() != null && first.getGrade().compareTo(sc.getGrade()) == 0);
                    if (!gradeEqual) {
                        consistent = false;
                        result.append("警告: 成绩不一致！\n");
                    }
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
    public void resolveConflict(String sno, String cno, String chosenDb) {
        long startTime = System.currentTimeMillis();
        SCId id = new SCId(sno, cno);
        JpaRepository<SC, SCId> winnerRepo = getRepositoryByName(chosenDb);
        SC winnerEntity = winnerRepo.findById(id).orElseThrow(() -> new RuntimeException("在 " + chosenDb + " 中找不到该记录"));

        getTargetRepositories(chosenDb).forEach(targetRepo -> {
            SC copy = copyForSync(winnerEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            syncToDatabaseWithLog(targetRepo, targetDb, id, copy, "UPDATE", startTime, chosenDb);
        });
        newLogService.logSuccess("RESOLVE_CONFLICT", "SC", sno + "-" + cno, chosenDb, "ALL", "用户手动解决冲突", "user", 0L);
    }
}