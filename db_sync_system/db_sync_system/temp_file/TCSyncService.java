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

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * TC (授课表) 同步服务实现类
 * 包含增删查及多库同步逻辑
 * 注意：TC 表只有复合主键，因此没有 update 操作，只有 create 和 delete
 */
@Service
public class TCSyncService extends AbstractSyncService_final<TC, TCId> {

    @Autowired private MysqlTCRepository mysqlRepo;
    @Autowired private OracleTCRepository oracleRepo;
    @Autowired private SqlServerTCRepository sqlserverRepo;

    // 注入日志服务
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

    /**
     * 【核心】对象清洗：解决跨库 Entity 代理问题
     * 必须手动重建 Teacher 和 Course 的外键对象，只保留 ID
     */
    @Override
    protected TC copyForSync(TC source) {
        TC target = new TC();

        // 1. 清洗 Teacher 外键 (只留 tno)
        if (source.getTeacher() != null) {
            Teacher cleanTeacher = new Teacher();
            cleanTeacher.setTno(source.getTeacher().getTno());
            target.setTeacher(cleanTeacher);
        }

        // 2. 清洗 Course 外键 (只留 cno)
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
     * 创建授课记录 (TC)
     */
    @Transactional
    public TC createTC(TC tc, String sourceDb) {
        long startTime = System.currentTimeMillis();

        // 校验外键完整性
        if (tc.getTeacher() == null || tc.getCourse() == null) {
            throw new IllegalArgumentException("必须指定教师(tno)和课程(cno)");
        }

        TCId id = new TCId(tc.getTeacher().getTno(), tc.getCourse().getCno());

        // 1. 唯一性校验
        if (getAllRepositories().stream().anyMatch(repo -> repo.existsById(id))) {
            throw new RuntimeException("该教师已讲授该课程，无需重复添加！");
        }

        // 2. 源库保存
        JpaRepository<TC, TCId> sourceRepo = getRepositoryByName(sourceDb);
        TC saved = sourceRepo.save(tc);

        // 3. 广播同步
        broadcastToOthers(saved, id, sourceDb, "CREATE", startTime);

        return saved;
    }

    /**
     * 删除授课记录
     */
    @Transactional
    public void deleteTC(String tno, String cno, String sourceDb) {
        long startTime = System.currentTimeMillis();
        TCId id = new TCId(tno, cno);

        // 1. 源库删除
        getRepositoryByName(sourceDb).deleteById(id);

        // 2. 广播删除
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            String targetDb = getDbNameByRepository(targetRepo);
            // 【修改】调用父类删除同步方法，传入所有必要参数
            syncDeleteToDatabaseWithLog(targetRepo, targetDb, id, "DELETE", startTime, sourceDb);
        });
    }

    /**
     * 全量同步 TC 表
     */
    @Transactional
    public void syncAllTC(String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<TC, TCId> sourceRepo = getRepositoryByName(sourceDb);
        List<TC> allRecords = sourceRepo.findAll();

        for (TC tc : allRecords) {
            // 构建 ID
            TCId id = new TCId(tc.getTeacher().getTno(), tc.getCourse().getCno());
            broadcastToOthers(tc, id, sourceDb, "BATCH_SYNC", startTime);
        }

        // 记录批量日志
        long duration = System.currentTimeMillis() - startTime;
        String targetDbs = getTargetRepositories(sourceDb).stream()
                .map(this::getDbNameByRepository).collect(Collectors.joining(","));

        newLogService.logBatchOperation("BATCH_SYNC", "TC", sourceDb,
                targetDbs, "SUCCESS", "批量同步完成", "system",
                duration, allRecords.size());
    }

    // -----------------------------------------------------
    // 私有辅助方法：广播逻辑
    // -----------------------------------------------------

    private void broadcastToOthers(TC sourceEntity, TCId id, String sourceDb, String opType, long startTime) {
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            // 关键：清洗对象，防止 detached entity 报错
            TC copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            // 【修改】调用父类通用同步逻辑，传入所有必要参数
            syncToDatabaseWithLog(targetRepo, targetDb, id, copy, opType, startTime, sourceDb);
        });
    }

    // -----------------------------------------------------
    // 查询方法 (直接调用 Repository 接口)
    // -----------------------------------------------------

    public List<TC> findAll() { return mysqlRepo.findAll(); }

    // 查找特定授课记录
    public TC findById(String tno, String cno) {
        return mysqlRepo.findById(new TCId(tno, cno)).orElse(null);
    }

    // 查询某个教师的所有授课
    public List<TC> findByTeacherTno(String tno) {
        return mysqlRepo.findByTeacherTno(tno);
    }

    // 查询某门课的所有授课教师
    public List<TC> findByCourseCno(String cno) {
        return mysqlRepo.findByCourseCno(cno);
    }

    // -----------------------------------------------------
    // 辅助与统计
    // -----------------------------------------------------

    /**
     * 适配 DTO 请求 (CreateTCRequest)
     */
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

    // 统计相关代理方法
    public Object[] getSyncStatistics() { return newLogService.getSyncStatistics(); }
    public Object[] getTableStatistics() { return newLogService.getTableStatistics("TC"); }
    public Double getTCSyncSuccessRate() {
        return newLogService.getSuccessRate("TC", java.time.LocalDateTime.now().minusDays(7), java.time.LocalDateTime.now());
    }

    /**
     * 一致性检查
     * 只需要检查记录是否存在，因为 TC 表没有普通字段需要比对
     */
    public String checkConsistency(String tno, String cno) {
        StringBuilder result = new StringBuilder();
        result.append("TC数据一致性检查 - Tno:").append(tno).append(", Cno:").append(cno).append("\n");

        TCId id = new TCId(tno, cno);
        List<JpaRepository<TC, TCId>> repositories = getAllRepositories();
        boolean consistent = true;

        // 记录状态：0-未找到，1-存在
        int[] states = new int[repositories.size()];
        String[] dbNames = new String[repositories.size()];

        for (int i = 0; i < repositories.size(); i++) {
            JpaRepository<TC, TCId> repo = repositories.get(i);
            dbNames[i] = getDbNameByRepository(repo);
            states[i] = repo.existsById(id) ? 1 : 0;
            result.append(dbNames[i]).append(": ").append(states[i] == 1 ? "存在" : "未找到").append("\n");
        }

        // 检查所有状态是否一致
        int firstState = states[0];
        for (int state : states) {
            if (state != firstState) {
                consistent = false;
                break;
            }
        }

        if (!consistent) {
            result.append("警告: 数据不一致（部分数据库缺失该记录）！\n");
        }

        result.append("总体结果: ").append(consistent ? "数据一致" : "数据不一致");
        return result.toString();
    }
}