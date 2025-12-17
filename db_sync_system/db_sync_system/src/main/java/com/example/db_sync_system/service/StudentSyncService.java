package com.example.db_sync_system.service;

import com.example.db_sync_system.dto.CreateStudentRequest;
import com.example.db_sync_system.entity.Student;
import com.example.db_sync_system.repo.mysql.MysqlStudentRepository;
import com.example.db_sync_system.repo.oracle.OracleStudentRepository;
import com.example.db_sync_system.repo.sqlserver.SqlserverStudentRepository;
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
public class StudentSyncService extends AbstractSyncService_final<Student, String> {

    @Autowired private MysqlStudentRepository mysqlRepo;
    @Autowired private OracleStudentRepository oracleRepo;
    @Autowired private SqlserverStudentRepository sqlserverRepo;

    @Autowired private new_LogService newLogService;

    @Override
    protected List<JpaRepository<Student, String>> getAllRepositories() {
        return Arrays.asList(mysqlRepo, oracleRepo, sqlserverRepo);
    }

    @Override
    protected JpaRepository<Student, String> getRepositoryByName(String dbName) {
        return switch (dbName.toLowerCase()) {
            case "mysql" -> mysqlRepo;
            case "oracle" -> oracleRepo;
            case "sqlserver" -> sqlserverRepo;
            default -> throw new IllegalArgumentException("Unknown DB: " + dbName);
        };
    }

    @Override
    protected String getEntityName() { return "Student"; }

    // 【新增】实现父类的 getId 方法
    @Override
    protected String getId(Student entity) {
        return entity.getSno();
    }

    @Override
    protected Student copyForSync(Student source) {
        Student target = new Student();
        BeanUtils.copyProperties(source, target);
        return target;
    }

    // -----------------------------------------------------
    // 核心业务方法
    // -----------------------------------------------------

    @Transactional
    public Student createStudent(Student student, String sourceDb) {
        long startTime = System.currentTimeMillis();
        String sno = student.getSno();

        if (getAllRepositories().stream().anyMatch(repo -> repo.existsById(sno))) {
            throw new RuntimeException("学号 " + sno + " 已存在！");
        }

        JpaRepository<Student, String> sourceRepo = getRepositoryByName(sourceDb);
        Student saved = sourceRepo.save(student);
        broadcastToOthers(saved, sno, sourceDb, "CREATE", startTime);
        return saved;
    }

    @Transactional
    public Student updateStudent(String sno, Student updated, String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<Student, String> sourceRepo = getRepositoryByName(sourceDb);

        Student student = sourceRepo.findById(sno)
                .orElseThrow(() -> new RuntimeException("未找到学生: " + sno));

        BeanUtils.copyProperties(updated, student, "sno");
        Student saved = sourceRepo.save(student);
        broadcastToOthers(saved, sno, sourceDb, "UPDATE", startTime);
        return saved;
    }

    @Transactional
    public void deleteStudent(String sno, String sourceDb) {
        long startTime = System.currentTimeMillis();
        getRepositoryByName(sourceDb).deleteById(sno);
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            String targetDb = getDbNameByRepository(targetRepo);
            syncDeleteToDatabaseWithLog(targetRepo, targetDb, sno, "DELETE", startTime, sourceDb);
        });
    }

    @Transactional
    public List<ConflictReportDTO> syncAllStudents(String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<Student, String> sourceRepo = getRepositoryByName(sourceDb);
        List<Student> allStudents = sourceRepo.findAll();

        List<ConflictReportDTO> reports = new ArrayList<>();
        int successCount = 0;
        int conflictCount = 0;

        // 1. 常规同步与冲突检测
        for (Student student : allStudents) {
            String id = student.getSno();
            List<String> conflicts = broadcastToOthersReturningConflicts(student, id, sourceDb, "BATCH_SYNC", startTime);

            if (!conflicts.isEmpty()) {
                conflictCount++;
                sortDatabases(conflicts);
                Map<String, Object> dbData = collectDataFromAllDbs(id);
                reports.add(new ConflictReportDTO("Student", id, null, conflicts, dbData));
            } else {
                successCount++;
            }
        }

        long duration = System.currentTimeMillis() - startTime;
        String targetDbs = getTargetRepositories(sourceDb).stream()
                .map(this::getDbNameByRepository).collect(Collectors.joining(","));

        // 记录常规同步日志
        if (successCount > 0) {
            newLogService.logBatchOperation("BATCH_SYNC", "Student", sourceDb, targetDbs,
                    "SUCCESS", "批量同步成功部分", "system", duration, successCount);
        }
        if (conflictCount > 0) {
            newLogService.logBatchOperation("BATCH_SYNC", "Student", sourceDb, targetDbs,
                    "CONFLICT", "批量同步发现冲突", "system", duration, conflictCount);
        }
        if (allStudents.isEmpty()) {
            newLogService.logBatchOperation("BATCH_SYNC", "Student", sourceDb, targetDbs,
                    "SUCCESS", "批量同步完成(无数据)", "system", duration, 0);
        }

        // 2. 【新增】孤儿数据检测
        List<ConflictReportDTO> orphanReports = checkOrphanData(sourceDb, allStudents);
        if (!orphanReports.isEmpty()) {
            reports.addAll(orphanReports);

            // 记录日志：发现孤儿数据
            // 注意：这里传入 orphanReports.size() 作为 Integer，new_LogService 会自动拼接到 message 中
            newLogService.logBatchOperation("CHECK_ORPHANS", "Student", sourceDb, "Multiple",
                    "WARNING", "发现孤儿数据(源库缺失)", "system", 0L, orphanReports.size());
        }

        if (!reports.isEmpty()) {
            sendSyncConflictEmail("Student", reports);
        }

        return reports;
    }

    private void broadcastToOthers(Student sourceEntity, String id, String sourceDb, String opType, long startTime) {
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            Student copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            syncToDatabaseWithLog(targetRepo, targetDb, id, copy, opType, startTime, sourceDb);
        });
    }

    private List<String> broadcastToOthersReturningConflicts(Student sourceEntity, String id, String sourceDb, String opType, long startTime) {
        List<String> conflictDbs = new ArrayList<>();
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            Student copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            String status = syncToDatabaseWithLog(targetRepo, targetDb, id, copy, opType, startTime, sourceDb);
            if ("CONFLICT".equals(status)) {
                conflictDbs.add(targetDb);
            }
        });
        return conflictDbs;
    }

    public Student findBySno(String sno) { return mysqlRepo.findById(sno).orElse(null); }
    public List<Student> findAll() { return mysqlRepo.findAll(); }
    public List<Student> findBySname(String sname) { return mysqlRepo.findBySname(sname); }
    public List<Student> findBySdept(String sdept) { return mysqlRepo.findBySdept(sdept); }
    public List<Student> findBySsex(String ssex) { return mysqlRepo.findBySsex(ssex); }

    @Override
    protected String getDbNameByRepository(JpaRepository<Student, String> repo) {
        if (repo == mysqlRepo) return "mysql";
        if (repo == oracleRepo) return "oracle";
        if (repo == sqlserverRepo) return "sqlserver";
        return "unknown";
    }

    public Object[] getSyncStatistics() { return newLogService.getSyncStatistics(); }
    public Object[] getTableStatistics() { return newLogService.getTableStatistics("Student"); }
    public Double getStudentSyncSuccessRate() {
        return newLogService.getSuccessRate("Student", java.time.LocalDateTime.now().minusDays(7), java.time.LocalDateTime.now());
    }
    public Long getStudentAverageSyncDuration() { return newLogService.getAverageSyncDuration("Student"); }

    @Transactional
    public Student createStudentWithRequest(CreateStudentRequest request) {
        return createStudent(request.getStudent(), request.getSourceDb());
    }

    @Transactional
    public void resolveConflict(String sno, String chosenDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<Student, String> winnerRepo = getRepositoryByName(chosenDb);
        Student winnerEntity = winnerRepo.findById(sno)
                .orElseThrow(() -> new RuntimeException("在 " + chosenDb + " 中找不到该记录，无法作为解决冲突的依据"));

        getTargetRepositories(chosenDb).forEach(targetRepo -> {
            Student copy = copyForSync(winnerEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            syncToDatabaseWithLog(targetRepo, targetDb, sno, copy, "UPDATE", startTime, chosenDb);
        });

        newLogService.logSuccess("RESOLVE_CONFLICT", "Student", sno, chosenDb, "ALL",
                "用户手动解决冲突，以 " + chosenDb + " 为准", "user", 0L);
    }

    public String checkConsistency(String studentSno) {
        StringBuilder result = new StringBuilder();
        result.append("学生数据一致性检查 - 学号: ").append(studentSno).append("\n");
        List<JpaRepository<Student, String>> repositories = getAllRepositories();
        Student firstStudent = null;
        boolean consistent = true;
        for (JpaRepository<Student, String> repo : repositories) {
            Optional<Student> studentOpt = repo.findById(studentSno);
            String dbName = getDbNameByRepository(repo);
            if (studentOpt.isPresent()) {
                Student student = studentOpt.get();
                result.append(dbName).append(": 存在 - ").append(student.getSname()).append("\n");
                if (firstStudent == null) firstStudent = student;
                else if (!firstStudent.getSname().equals(student.getSname()) || !firstStudent.getSsex().equals(student.getSsex()) || !firstStudent.getSage().equals(student.getSage()) || !firstStudent.getSdept().equals(student.getSdept())) {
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