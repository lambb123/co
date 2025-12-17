package com.example.db_sync_system.service;

import com.example.db_sync_system.dto.CreateTCRequest;
import com.example.db_sync_system.entity.Course;
import com.example.db_sync_system.entity.TC;
import com.example.db_sync_system.entity.TCId;
import com.example.db_sync_system.entity.Teacher;
import com.example.db_sync_system.repo.mysql.MysqlTCRepository;
import com.example.db_sync_system.repo.oracle.OracleTCRepository;
import com.example.db_sync_system.repo.sqlserver.SqlServerTCRepository;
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
public class TCSyncService extends AbstractSyncService_final<TC, TCId> {

    @Autowired private MysqlTCRepository mysqlRepo;
    @Autowired private OracleTCRepository oracleRepo;
    @Autowired private SqlServerTCRepository sqlserverRepo;

    @Autowired private new_LogService newLogService;

    @Override
    protected List<JpaRepository<TC, TCId>> getAllRepositories() {
        return Arrays.asList(mysqlRepo, oracleRepo, sqlserverRepo);
    }

    @Override
    protected JpaRepository<TC, TCId> getRepositoryByName(String dbName) {
        return switch (dbName.toLowerCase().trim()) {
            case "mysql" -> mysqlRepo;
            case "oracle" -> oracleRepo;
            case "sqlserver" -> sqlserverRepo;
            default -> throw new IllegalArgumentException("Unknown database name: " + dbName);
        };
    }

    @Override
    protected String getEntityName() { return "TC"; }

    // 【新增】实现父类的 getId 方法
    @Override
    protected TCId getId(TC entity) {
        return new TCId(entity.getTeacher().getTno(), entity.getCourse().getCno());
    }

    @Override
    protected TC copyForSync(TC source) {
        TC target = new TC();
        if (source.getTeacher() != null) {
            Teacher cleanTeacher = new Teacher();
            cleanTeacher.setTno(source.getTeacher().getTno());
            target.setTeacher(cleanTeacher);
        }
        if (source.getCourse() != null) {
            Course cleanCourse = new Course();
            cleanCourse.setCno(source.getCourse().getCno());
            target.setCourse(cleanCourse);
        }
        return target;
    }

    @Transactional
    public TC createTC(TC tc, String sourceDb) {
        long startTime = System.currentTimeMillis();
        if (tc.getTeacher() == null || tc.getCourse() == null) {
            throw new IllegalArgumentException("必须指定教师(tno)和课程(cno)");
        }
        TCId id = new TCId(tc.getTeacher().getTno(), tc.getCourse().getCno());
        if (getAllRepositories().stream().anyMatch(repo -> repo.existsById(id))) {
            throw new RuntimeException("该教师已讲授该课程，无需重复添加！");
        }
        JpaRepository<TC, TCId> sourceRepo = getRepositoryByName(sourceDb);
        TC saved = sourceRepo.save(tc);
        broadcastToOthers(saved, id, sourceDb, "CREATE", startTime);
        return saved;
    }

    @Transactional
    public void deleteTC(String tno, String cno, String sourceDb) {
        long startTime = System.currentTimeMillis();
        TCId id = new TCId(tno, cno);
        getRepositoryByName(sourceDb).deleteById(id);
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            String targetDb = getDbNameByRepository(targetRepo);
            syncDeleteToDatabaseWithLog(targetRepo, targetDb, id, "DELETE", startTime, sourceDb);
        });
    }

    @Transactional
    public List<ConflictReportDTO> syncAllTC(String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<TC, TCId> sourceRepo = getRepositoryByName(sourceDb);
        List<TC> allRecords = sourceRepo.findAll();

        List<ConflictReportDTO> reports = new ArrayList<>();
        int successCount = 0;
        int conflictCount = 0;

        // 1. 常规同步
        for (TC tc : allRecords) {
            TCId id = new TCId(tc.getTeacher().getTno(), tc.getCourse().getCno());
            List<String> conflicts = broadcastToOthersReturningConflicts(tc, id, sourceDb, "BATCH_SYNC", startTime);

            if (!conflicts.isEmpty()) {
                conflictCount++;
                sortDatabases(conflicts);
                // 收集详细数据
                Map<String, Object> dbData = collectDataFromAllDbs(id);
                reports.add(new ConflictReportDTO("TC", id.getTeacher(), id.getCourse(), conflicts, dbData));
            } else {
                successCount++;
            }
        }

        long duration = System.currentTimeMillis() - startTime;
        String targetDbs = getTargetRepositories(sourceDb).stream()
                .map(this::getDbNameByRepository).collect(Collectors.joining(","));

        // 记录常规日志
        if (successCount > 0) {
            newLogService.logBatchOperation("BATCH_SYNC", "TC", sourceDb, targetDbs, "SUCCESS", "批量同步成功部分", "system", duration, successCount);
        }
        if (conflictCount > 0) {
            newLogService.logBatchOperation("BATCH_SYNC", "TC", sourceDb, targetDbs, "CONFLICT", "批量同步发现冲突", "system", duration, conflictCount);
        }
        if (allRecords.isEmpty()) {
            newLogService.logBatchOperation("BATCH_SYNC", "TC", sourceDb, targetDbs, "SUCCESS", "批量同步完成(无数据)", "system", duration, 0);
        }

        // 2. 【新增】孤儿数据检测
        List<ConflictReportDTO> orphanReports = checkOrphanData(sourceDb, allRecords);

        // 修正复合主键的 ID 显示问题 (补全 id2)
        for (ConflictReportDTO report : orphanReports) {
            for (Object entityObj : report.getDbData().values()) {
                if (entityObj instanceof TC) {
                    TC orphanEntity = (TC) entityObj;
                    report.setId1(orphanEntity.getTeacher().getTno());
                    report.setId2(orphanEntity.getCourse().getCno());
                    break;
                }
            }
        }

        if (!orphanReports.isEmpty()) {
            reports.addAll(orphanReports);
            newLogService.logBatchOperation("CHECK_ORPHANS", "TC", sourceDb, "Multiple",
                    "WARNING", "发现孤儿数据(源库缺失)", "system", 0L, orphanReports.size());
        }

        if (!reports.isEmpty()) {
            sendSyncConflictEmail("TC", reports);
        }
        return reports;
    }

    private List<String> broadcastToOthersReturningConflicts(TC sourceEntity, TCId id, String sourceDb, String opType, long startTime) {
        List<String> conflictDbs = new ArrayList<>();
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            TC copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            String status = syncToDatabaseWithLog(targetRepo, targetDb, id, copy, opType, startTime, sourceDb);
            if ("CONFLICT".equals(status)) {
                conflictDbs.add(targetDb);
            }
        });
        return conflictDbs;
    }

    private void broadcastToOthers(TC sourceEntity, TCId id, String sourceDb, String opType, long startTime) {
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            TC copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            syncToDatabaseWithLog(targetRepo, targetDb, id, copy, opType, startTime, sourceDb);
        });
    }

    public List<TC> findAll() { return mysqlRepo.findAll(); }
    public TC findById(String tno, String cno) { return mysqlRepo.findById(new TCId(tno, cno)).orElse(null); }
    public List<TC> findByTeacherTno(String tno) { return mysqlRepo.findByTeacherTno(tno); }
    public List<TC> findByCourseCno(String cno) { return mysqlRepo.findByCourseCno(cno); }

    @Transactional
    public TC createTCWithRequest(CreateTCRequest request) {
        return createTC(request.getTC(), request.getSourceDb());
    }

    @Override
    protected String getDbNameByRepository(JpaRepository<TC, TCId> repo) {
        if (repo == mysqlRepo) return "mysql";
        if (repo == oracleRepo) return "oracle";
        if (repo == sqlserverRepo) return "sqlserver";
        return "unknown";
    }

    public Object[] getSyncStatistics() { return newLogService.getSyncStatistics(); }
    public Object[] getTableStatistics() { return newLogService.getTableStatistics("TC"); }
    public Double getTCSyncSuccessRate() { return newLogService.getSuccessRate("TC", java.time.LocalDateTime.now().minusDays(7), java.time.LocalDateTime.now()); }

    public String checkConsistency(String tno, String cno) {
        // ... (保持原样)
        StringBuilder result = new StringBuilder();
        result.append("TC数据一致性检查 - Tno:").append(tno).append(", Cno:").append(cno).append("\n");
        TCId id = new TCId(tno, cno);
        List<JpaRepository<TC, TCId>> repositories = getAllRepositories();
        boolean consistent = true;
        int[] states = new int[repositories.size()];
        String[] dbNames = new String[repositories.size()];
        for (int i = 0; i < repositories.size(); i++) {
            JpaRepository<TC, TCId> repo = repositories.get(i);
            dbNames[i] = getDbNameByRepository(repo);
            states[i] = repo.existsById(id) ? 1 : 0;
            result.append(dbNames[i]).append(": ").append(states[i] == 1 ? "存在" : "未找到").append("\n");
        }
        int firstState = states[0];
        for (int state : states) {
            if (state != firstState) {
                consistent = false;
                break;
            }
        }
        if (!consistent) result.append("警告: 数据不一致（部分数据库缺失该记录）！\n");
        result.append("总体结果: ").append(consistent ? "数据一致" : "数据不一致");
        return result.toString();
    }

    @Transactional
    public void resolveConflict(String tno, String cno, String chosenDb) {
        long startTime = System.currentTimeMillis();
        TCId id = new TCId(tno, cno);
        JpaRepository<TC, TCId> winnerRepo = getRepositoryByName(chosenDb);
        TC winnerEntity = winnerRepo.findById(id).orElseThrow(() -> new RuntimeException("在 " + chosenDb + " 中找不到该记录"));

        getTargetRepositories(chosenDb).forEach(targetRepo -> {
            TC copy = copyForSync(winnerEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            syncToDatabaseWithLog(targetRepo, targetDb, id, copy, "UPDATE", startTime, chosenDb);
        });
        newLogService.logSuccess("RESOLVE_CONFLICT", "TC", tno + "-" + cno, chosenDb, "ALL", "用户手动解决冲突", "user", 0L);
    }
}