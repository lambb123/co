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

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * SC (选课表) 同步服务实现类
 * 包含增删改查及多库同步逻辑
 */
@Service
public class SCSyncService extends AbstractSyncService_final<SC, SCId> {

    @Autowired private MysqlSCRepository mysqlRepo;
    @Autowired private OracleSCRepository oracleRepo;
    @Autowired private SqlServerSCRepository sqlserverRepo;

    // 注入日志服务，用于统计和记录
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

    /**
     * 【核心】对象清洗：解决跨库 Entity 代理问题
     * 必须手动重建 Student 和 Course 的外键对象，只保留 ID
     */
    @Override
    protected SC copyForSync(SC source) {
        SC target = new SC();

        // 1. 复制成绩
        target.setGrade(source.getGrade());

        // 2. 清洗 Student 外键 (只留 sno)
        if (source.getStudent() != null) {
            Student cleanStudent = new Student();
            cleanStudent.setSno(source.getStudent().getSno());
            target.setStudent(cleanStudent);
        }

        // 3. 清洗 Course 外键 (只留 cno)
        if (source.getCourse() != null) {
            Course cleanCourse = new Course();
            cleanCourse.setCno(source.getCourse().getCno());
            target.setCourse(cleanCourse);
        }

        return target;
    }

    // -----------------------------------------------------
    // 核心业务方法 (CRUD + 同步)
    // -----------------------------------------------------

    /**
     * 创建选课记录 (SC)
     */
    @Transactional
    public SC createSC(SC sc, String sourceDb) {
        long startTime = System.currentTimeMillis();

        // 校验外键完整性
        if (sc.getStudent() == null || sc.getCourse() == null) {
            throw new IllegalArgumentException("必须指定学生(sno)和课程(cno)");
        }

        SCId id = new SCId(sc.getStudent().getSno(), sc.getCourse().getCno());

        // 1. 唯一性校验
        if (getAllRepositories().stream().anyMatch(repo -> repo.existsById(id))) {
            throw new RuntimeException("该学生已选修该课程，无需重复添加！");
        }

        // 2. 源库保存
        JpaRepository<SC, SCId> sourceRepo = getRepositoryByName(sourceDb);
        SC saved = sourceRepo.save(sc);

        // 3. 广播同步
        broadcastToOthers(saved, id, sourceDb, "CREATE", startTime);

        return saved;
    }

    /**
     * 更新选课记录 (通常是更新成绩)
     * 注意：主键 (sno + cno) 不可更改
     */
    @Transactional
    public SC updateSC(String sno, String cno, BigDecimal newGrade, String sourceDb) {
        long startTime = System.currentTimeMillis();
        SCId id = new SCId(sno, cno);

        JpaRepository<SC, SCId> sourceRepo = getRepositoryByName(sourceDb);

        // 1. 在源库查找
        SC sc = sourceRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("未找到选课记录: Sno=" + sno + ", Cno=" + cno));

        // 2. 更新成绩
        sc.setGrade(newGrade);
        SC saved = sourceRepo.save(sc);

        // 3. 广播同步
        broadcastToOthers(saved, id, sourceDb, "UPDATE", startTime);

        return saved;
    }

    /**
     * 删除选课记录
     */
    @Transactional
    public void deleteSC(String sno, String cno, String sourceDb) {
        long startTime = System.currentTimeMillis();
        SCId id = new SCId(sno, cno);

        // 1. 源库删除
        getRepositoryByName(sourceDb).deleteById(id);

        // 2. 广播删除
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            String targetDb = getDbNameByRepository(targetRepo);
            deleteFromDatabaseWithLog(targetDb, id, "DELETE", startTime);
        });
    }

    /**
     * 全量同步 SC 表
     */
    @Transactional
    public void syncAllSC(String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<SC, SCId> sourceRepo = getRepositoryByName(sourceDb);
        List<SC> allRecords = sourceRepo.findAll();

        for (SC sc : allRecords) {
            // 构建 ID
            SCId id = new SCId(sc.getStudent().getSno(), sc.getCourse().getCno());
            broadcastToOthers(sc, id, sourceDb, "BATCH_SYNC", startTime);
        }

        // 记录批量日志
        long duration = System.currentTimeMillis() - startTime;
        String targetDbs = getTargetRepositories(sourceDb).stream()
                .map(this::getDbNameByRepository).collect(Collectors.joining(","));

        newLogService.logBatchOperation("BATCH_SYNC", "SC", sourceDb,
                targetDbs, "SUCCESS", "批量同步完成", "system",
                duration, allRecords.size());
    }

    // -----------------------------------------------------
    // 私有辅助方法：广播逻辑
    // -----------------------------------------------------

    private void broadcastToOthers(SC sourceEntity, SCId id, String sourceDb, String opType, long startTime) {
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            // 关键：清洗对象，防止 detached entity 报错
            SC copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            // 调用父类通用同步逻辑
            syncToDatabaseWithLog(targetDb, id, copy, opType, startTime);
        });
    }

    // -----------------------------------------------------
    // 查询方法 (直接调用 Repository 接口)
    // -----------------------------------------------------

    public List<SC> findAll() { return mysqlRepo.findAll(); }

    // 查找特定选课记录
    public SC findById(String sno, String cno) {
        return mysqlRepo.findById(new SCId(sno, cno)).orElse(null);
    }

    // 查询某个学生的所有选课
    public List<SC> findByStudentSno(String sno) {
        return mysqlRepo.findByStudentSno(sno);
    }

    // 查询某门课的所有选课学生
    public List<SC> findByCourseCno(String cno) {
        return mysqlRepo.findByCourseCno(cno);
    }

    // -----------------------------------------------------
    // 辅助与统计
    // -----------------------------------------------------

    /**
     * 适配 DTO 请求 (CreateSCRequest)
     */
    @Transactional
    public SC createSCWithRequest(CreateSCRequest request) {
        return createSC(request.getSC(), request.getSourceDb());
    }

    private String getDbNameByRepository(JpaRepository<SC, SCId> repo) {
        if (repo == mysqlRepo) return "mysql";
        if (repo == oracleRepo) return "oracle";
        if (repo == sqlserverRepo) return "sqlserver";
        return "unknown";
    }

    // 统计相关代理方法
    public Object[] getSyncStatistics() { return newLogService.getSyncStatistics(); }
    public Object[] getTableStatistics() { return newLogService.getTableStatistics("SC"); }
    public Double getSCSyncSuccessRate() {
        return newLogService.getSuccessRate("SC", java.time.LocalDateTime.now().minusDays(7), java.time.LocalDateTime.now());
    }

    /**
     * 一致性检查
     */
    public String checkConsistency(String sno, String cno) {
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
                    // 比较成绩是否一致 (注意 BigDecimal 比较推荐用 compareTo)
                    boolean gradeEqual = (first.getGrade() == null && sc.getGrade() == null) ||
                            (first.getGrade() != null && sc.getGrade() != null &&
                                    first.getGrade().compareTo(sc.getGrade()) == 0);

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
}