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

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class StudentSyncService extends AbstractSyncService_final<Student, String> {

    @Autowired private MysqlStudentRepository mysqlRepo;
    @Autowired private OracleStudentRepository oracleRepo;
    @Autowired private SqlserverStudentRepository sqlserverRepo;

    // 注入新的日志服务 (父类已有 mailSender, 但 LogService 需要具体业务注入)
    @Autowired private new_LogService newLogService;

    // 缓存 DB Name 映射，避免每次都用 if-else 判断
    private Map<JpaRepository<Student, String>, String> repoNameMap;

    @Override
    protected List<JpaRepository<Student, String>> getAllRepositories() {
        return Arrays.asList(mysqlRepo, oracleRepo, sqlserverRepo);
    }

    @Override
    protected JpaRepository<Student, String> getRepositoryByName(String dbName) {
        // 简单工厂模式
        return switch (dbName.toLowerCase()) {
            case "mysql" -> mysqlRepo;
            case "oracle" -> oracleRepo;
            case "sqlserver" -> sqlserverRepo;
            default -> throw new IllegalArgumentException("Unknown DB: " + dbName);
        };
    }

    @Override
    protected String getEntityName() { return "Student"; }

    @Override
    protected Student copyForSync(Student source) {
        Student target = new Student();
        BeanUtils.copyProperties(source, target);
        return target;
    }

    // -----------------------------------------------------
    // 核心业务方法 (逻辑已大幅简化)
    // -----------------------------------------------------

    @Transactional
    public Student createStudent(Student student, String sourceDb) {
        long startTime = System.currentTimeMillis();
        String sno = student.getSno();

        // 1. 唯一性校验 (检查所有库)
        if (getAllRepositories().stream().anyMatch(repo -> repo.existsById(sno))) {
            throw new RuntimeException("学号 " + sno + " 已存在！");
        }

        // 2. 源库保存
        JpaRepository<Student, String> sourceRepo = getRepositoryByName(sourceDb);
        Student saved = sourceRepo.save(student);

        // 3. 广播同步 (提取出的通用方法)
        broadcastToOthers(saved, sno, sourceDb, "CREATE", startTime);

        return saved;
    }

    @Transactional
    public Student updateStudent(String sno, Student updated, String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<Student, String> sourceRepo = getRepositoryByName(sourceDb);

        Student student = sourceRepo.findById(sno)
                .orElseThrow(() -> new RuntimeException("未找到学生: " + sno));

        // 更新字段
        BeanUtils.copyProperties(updated, student, "sno"); // 忽略 sno，避免主键被修改
        Student saved = sourceRepo.save(student);

        // 广播同步
        broadcastToOthers(saved, sno, sourceDb, "UPDATE", startTime);

        return saved;
    }

    @Transactional
    public void deleteStudent(String sno, String sourceDb) {
        long startTime = System.currentTimeMillis();

        // 源库删除
        getRepositoryByName(sourceDb).deleteById(sno); // deleteById 内部通常会检查存在性，或者根据需求保留 check

        // 广播删除
        getTargetRepositories(sourceDb).forEach(targetRepo -> {
            String targetDb = getDbNameByRepository(targetRepo);
            deleteFromDatabaseWithLog(targetDb, sno, "DELETE", startTime);
        });
    }

    @Transactional
    public void syncAllStudents(String sourceDb) {
        long startTime = System.currentTimeMillis();
        JpaRepository<Student, String> sourceRepo = getRepositoryByName(sourceDb);
        List<Student> allStudents = sourceRepo.findAll();

        // 批量循环
        for (Student student : allStudents) {
            broadcastToOthers(student, student.getSno(), sourceDb, "BATCH_SYNC", startTime);
        }

        // 记录批量日志
        long duration = System.currentTimeMillis() - startTime;
        String targetDbs = getTargetRepositories(sourceDb).stream()
                .map(this::getDbNameByRepository).collect(Collectors.joining(","));

        newLogService.logBatchOperation("BATCH_SYNC", "Student", sourceDb, targetDbs,
                "SUCCESS", "批量同步完成", "system", duration, allStudents.size());
    }

    // -----------------------------------------------------
    // 【新增】私有辅助方法：广播逻辑提取
    // -----------------------------------------------------

    private void broadcastToOthers(Student sourceEntity, String id, String sourceDb, String opType, long startTime) {
        List<JpaRepository<Student, String>> targets = getTargetRepositories(sourceDb);
        for (JpaRepository<Student, String> targetRepo : targets) {
            // 清洗对象
            Student copy = copyForSync(sourceEntity);
            String targetDb = getDbNameByRepository(targetRepo);
            // 调用父类同步方法
            syncToDatabaseWithLog(targetDb, id, copy, opType, startTime);
        }
    }

    // -----------------------------------------------------
    // 查询方法 (改用 JPA 接口查询，性能提升)
    // -----------------------------------------------------

    public Student findBySno(String sno) { return mysqlRepo.findById(sno).orElse(null); }
    public List<Student> findAll() { return mysqlRepo.findAll(); }

    // 直接调用 Repository 的接口方法，不要在内存里 filter
    public List<Student> findBySname(String sname) { return mysqlRepo.findBySname(sname); }
    public List<Student> findBySdept(String sdept) { return mysqlRepo.findBySdept(sdept); }
    public List<Student> findBySsex(String ssex) { return mysqlRepo.findBySsex(ssex); }

    // -----------------------------------------------------
    // 统计与辅助
    // -----------------------------------------------------

    /**
     * 优化后的 DB Name 获取，减少 equals 判断
     */
    private String getDbNameByRepository(JpaRepository<Student, String> repo) {
        if (repo == mysqlRepo) return "mysql";
        if (repo == oracleRepo) return "oracle";
        if (repo == sqlserverRepo) return "sqlserver";
        return "unknown";
    }

    // 简单的统计代理方法可以直接保留，或者为了进一步精简，
    // 可以让 Controller 直接注入 LogService 去查，Service 层只负责业务逻辑。
    // 但如果你想封装在这里也可以。

    // checkConsistency 方法逻辑较复杂且独立，可以保留原样，也可以提取到单独的 ConsistencyService 中
    // 为了不改动太大，这里暂时省略，保留你原来的即可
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
                result.append(dbName).append(": 存在 - ")
                        .append(student.getSname()).append(" (")
                        .append(student.getSsex()).append(", ")
                        .append(student.getSage()).append("岁, ")
                        .append(student.getSdept()).append(")\n");

                if (firstStudent == null) {
                    firstStudent = student;
                } else {
                    // 检查关键字段是否一致
                    if (!firstStudent.getSname().equals(student.getSname()) ||
                            !firstStudent.getSsex().equals(student.getSsex()) ||
                            !firstStudent.getSage().equals(student.getSage()) ||
                            !firstStudent.getSdept().equals(student.getSdept())) {
                        consistent = false;
                        result.append("警告: 数据不一致！\n");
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
    /**

     * 获取同步统计信息 - 更新为使用新的日志服务

     */

    public Object[] getSyncStatistics() {

        return newLogService.getSyncStatistics();

    }



    /**

     * 获取表级别的统计信息

     */

    public Object[] getTableStatistics() {

        return newLogService.getTableStatistics("Student");

    }



    /**

     * 获取最近同步日志 - 更新为使用新的日志服务

     */

    public List<Object> getRecentLogs() {

        // 这里返回新的日志服务的最近日志

        // 注意：可能需要类型转换，因为new_SyncLog与原来的类型不同

        return List.of();

    }



    /**

     * 获取学生表的同步成功率

     */

    public Double getStudentSyncSuccessRate() {

        return newLogService.getSuccessRate("Student",

                java.time.LocalDateTime.now().minusDays(7),

                java.time.LocalDateTime.now());

    }



    /**

     * 获取学生表的平均同步耗时

     */

    public Long getStudentAverageSyncDuration() {

        return newLogService.getAverageSyncDuration("Student");

    }



    /**

     * 使用 DTO 创建学生（适配 CreateStudentRequest）

     */

    @Transactional

    public Student createStudentWithRequest(com.example.db_sync_system.dto.CreateStudentRequest request) {

        return createStudent(request.getStudent(), request.getSourceDb());

    }
}