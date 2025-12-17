package com.example.db_sync_system.service;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;
import com.example.db_sync_system.dto.ConflictReportDTO;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

// T: 实体类型, ID: 主键类型
public abstract class AbstractSyncService_final<T, ID> {

    protected final Logger logger = LoggerFactory.getLogger(getClass());

    @Autowired
    protected JavaMailSender mailSender;

    @Autowired
    protected new_LogService newLogService;

    // -----------------------------------------------------
    // 抽象方法：交给子类实现
    // -----------------------------------------------------
    protected abstract List<JpaRepository<T, ID>> getAllRepositories();
    protected abstract JpaRepository<T, ID> getRepositoryByName(String dbName);
    protected abstract String getEntityName();

    /**
     * 【新增】让子类告诉父类如何获取实体的 ID
     */
    protected abstract ID getId(T entity);

    /**
     * 用于解决跨库同步时的实体"清洗"问题。
     */
    protected abstract T copyForSync(T sourceEntity);

    /**
     * 根据 Repository 实例获取数据库名称
     */
    protected abstract String getDbNameByRepository(JpaRepository<T, ID> repo);

    /**
     * 根据当前 sourceDb 获取除其自身以外的所有目标库
     */
    protected List<JpaRepository<T, ID>> getTargetRepositories(String sourceDb) {
        return getAllRepositories().stream()
                .filter(repo -> !sourceDb.equalsIgnoreCase(getDbNameByRepository(repo)))
                .collect(Collectors.toList());
    }

    // -----------------------------------------------------
    // ★★★ 核心同步逻辑方法 ★★★
    // -----------------------------------------------------

    /**
     * 核心同步方法：返回执行状态字符串
     * 返回值: "SUCCESS", "CONFLICT", "FAILED"
     */
    @Transactional(transactionManager = "syncTransactionManager")
    protected String syncToDatabaseWithLog(JpaRepository<T, ID> targetRepo,
                                           String targetDb,
                                           ID id,
                                           T entity,
                                           String opType,
                                           long startTime,
                                           String sourceDb) {

        String entityName = getEntityName();
        String operator = "system";
        String message = "";
        long duration = 0;

        try {
            Optional<T> existingOpt = targetRepo.findById(id);

            if (existingOpt.isPresent()) {
                if ("UPDATE".equalsIgnoreCase(opType)) {
                    // UPDATE操作直接覆盖
                }
                else {
                    T existingEntity = existingOpt.get();
                    if (isContentEqual(entity, existingEntity)) {
                        duration = System.currentTimeMillis() - startTime;
                        message = String.format("Skipped sync for %s [ID: %s] from %s to %s because data is identical.",
                                entityName, id, sourceDb, targetDb);
                        logSuccess(opType, entityName, id.toString(), sourceDb, targetDb, message, operator, duration);
                        return "SUCCESS";
                    } else {
                        message = String.format("Conflict detected: %s [ID: %s] exists in %s but has different data than %s.",
                                entityName, id, targetDb, sourceDb);
                        logConflict(opType, entityName, id.toString(), sourceDb, targetDb, message, operator);
                        logger.warn(message);
                        return "CONFLICT";
                    }
                }
            }

            targetRepo.save(entity);

            duration = System.currentTimeMillis() - startTime;
            message = String.format("Successfully synced %s [ID: %s] from %s to %s.", entityName, id, sourceDb, targetDb);

            logSuccess(opType, entityName, id.toString(), sourceDb, targetDb, message, operator, duration);
            logger.info(message);

            return "SUCCESS";

        } catch (Exception e) {
            duration = System.currentTimeMillis() - startTime;
            message = String.format("Failed to sync %s [ID: %s] from %s to %s. Error: %s",
                    entityName, id, sourceDb, targetDb, e.getMessage());

            logFailure(opType, entityName, id.toString(), sourceDb, targetDb, message, operator, duration);
            sendSyncFailureEmail(entityName, id.toString(), sourceDb, targetDb, opType, e);
            logger.error(message, e);

            return "FAILED";
        }
    }

    protected boolean isContentEqual(T newEntity, T existingEntity) {
        if (newEntity == null || existingEntity == null) {
            return false;
        }
        return newEntity.equals(existingEntity);
    }

    @Transactional(transactionManager = "syncTransactionManager")
    protected void syncDeleteToDatabaseWithLog(JpaRepository<T, ID> targetRepo,
                                               String targetDb,
                                               ID id,
                                               String opType,
                                               long startTime,
                                               String sourceDb) {
        String entityName = getEntityName();
        String operator = "system";
        String message = "";
        long duration = 0;

        try {
            targetRepo.deleteById(id);
            duration = System.currentTimeMillis() - startTime;
            message = String.format("Successfully synced DELETE for %s [ID: %s] from %s to %s.", entityName, id, sourceDb, targetDb);
            logSuccess(opType, entityName, id.toString(), sourceDb, targetDb, message, operator, duration);
            logger.info(message);
        } catch (Exception e) {
            duration = System.currentTimeMillis() - startTime;
            message = String.format("Failed to sync DELETE for %s [ID: %s] from %s to %s. Error: %s", entityName, id, sourceDb, targetDb, e.getMessage());
            logFailure(opType, entityName, id.toString(), sourceDb, targetDb, message, operator, duration);
            sendSyncFailureEmail(entityName, id.toString(), sourceDb, targetDb, opType, e);
            logger.error(message, e);
        }
    }

    // =========================================================
    // 【新增】孤儿数据检测核心逻辑
    // =========================================================
    /**
     * 检测并生成孤儿数据报告
     * @param sourceDb 当前选定的源数据库
     * @param sourceEntities 源数据库中的“正确”数据列表
     * @return 孤儿数据的 ConflictReportDTO 列表
     */
    protected List<ConflictReportDTO> checkOrphanData(String sourceDb, List<T> sourceEntities) {
        List<ConflictReportDTO> orphanReports = new ArrayList<>();
        String entityName = getEntityName();

        // 1. 获取源数据的 ID 集合 (使用 Set 提高查找性能)
        Set<ID> validIds = sourceEntities.stream()
                .map(this::getId)
                .collect(Collectors.toSet());

        // 2. 遍历其他所有目标库
        List<JpaRepository<T, ID>> targetRepos = getTargetRepositories(sourceDb);

        for (JpaRepository<T, ID> targetRepo : targetRepos) {
            String targetDbName = getDbNameByRepository(targetRepo);

            try {
                // 3. 查出该目标库的所有数据
                List<T> targetAll = targetRepo.findAll();

                // 4. 寻找孤儿 (在目标库有，但在源库 Set 中没有的)
                for (T targetEntity : targetAll) {
                    ID id = getId(targetEntity);

                    if (!validIds.contains(id)) {
                        // 发现孤儿数据！构造报告
                        Map<String, Object> dbData = new HashMap<>();
                        dbData.put(sourceDb, null); // 明确标记源库没有
                        dbData.put(targetDbName, targetEntity); // 标记该目标库有

                        List<String> conflictDbs = new ArrayList<>();
                        conflictDbs.add(targetDbName);

                        String idStr = id.toString();

                        // 构造报告 (id2 为 null，假设为单主键)
                        orphanReports.add(new ConflictReportDTO(entityName, idStr, null, conflictDbs, dbData));

                        logger.warn("Found orphan data in {}: ID={}", targetDbName, idStr);
                    }
                }
            } catch (Exception e) {
                logger.error("Error checking orphans for {}: {}", targetDbName, e.getMessage());
            }
        }
        return orphanReports;
    }

    // -----------------------------------------------------
    // 邮件通知方法
    // -----------------------------------------------------

    protected void sendSyncFailureEmail(String entityName, String entityId, String sourceDb, String targetDb, String opType, Exception e) {
        try {
            SimpleMailMessage mailMessage = new SimpleMailMessage();
            mailMessage.setFrom("1203659831@qq.com");
            mailMessage.setTo("2639486524@qq.com");
            mailMessage.setSubject("数据同步失败通知: " + opType + " " + entityName);

            String text = String.format(
                    "同步操作失败:\n实体类型: %s\n记录ID: %s\n操作类型: %s\n源数据库: %s\n目标数据库: %s\n错误信息: %s\n堆栈信息:\n%s",
                    entityName, entityId, opType, sourceDb, targetDb, e.getMessage(), e.toString()
            );

            mailMessage.setText(text);
            mailSender.send(mailMessage);
        } catch (Exception mailException) {
            logger.error("Failed to send sync failure email: {}", mailException.getMessage());
        }
    }

    protected void sendSyncConflictEmail(String tableName, List<ConflictReportDTO> conflicts) {
        if (conflicts == null || conflicts.isEmpty()) {
            return;
        }
        try {
            SimpleMailMessage mailMessage = new SimpleMailMessage();
            mailMessage.setFrom("1203659831@qq.com");
            mailMessage.setTo("2639486524@qq.com");
            mailMessage.setSubject("【同步警告】全量同步 " + tableName + " 表发现数据冲突");
            String text = String.format(
                    "系统通知：\n\n在执行 %s 表的全量同步任务时，检测到 %d 条异常数据（冲突或孤儿数据）。\n" +
                            "这些记录已被记录。如需解决，请登录系统查看。",
                    tableName, conflicts.size()
            );
            mailMessage.setText(text);
            mailSender.send(mailMessage);
        } catch (Exception e) {
            logger.error("发送冲突邮件失败: {}", e.getMessage());
        }
    }

    // -----------------------------------------------------
    // 日志记录包装方法
    // -----------------------------------------------------

    protected void logSuccess(String operationType, String entityName, String entityId,
                              String sourceDb, String targetDb, String message,
                              String operator, Long duration) {
        newLogService.logSuccess(operationType, entityName, entityId,
                sourceDb, targetDb, message, operator, duration);
    }

    protected void logFailure(String operationType, String entityName, String entityId,
                              String sourceDb, String targetDb, String message,
                              String operator, Long duration) {
        newLogService.logFailure(operationType, entityName, entityId,
                sourceDb, targetDb, message, operator, duration);
    }

    protected void logConflict(String operationType, String entityName, String entityId,
                               String sourceDb, String targetDb, String message,
                               String operator) {
        newLogService.logConflict(operationType, entityName, entityId,
                sourceDb, targetDb, message, operator);
    }

    protected void logBatchOperation(String operation, String tableName, String sourceDb,
                                     String targetDb, String status, String message,
                                     String operator, Long syncDuration, Integer recordCount) {
        newLogService.logBatchOperation(operation, tableName, sourceDb, targetDb,
                status, message, operator, syncDuration, recordCount);
    }

    // =========================================================
    // 辅助方法
    // =========================================================

    protected void sortDatabases(List<String> dbs) {
        dbs.sort((db1, db2) -> {
            int score1 = getDbScore(db1);
            int score2 = getDbScore(db2);
            return Integer.compare(score1, score2);
        });
    }

    protected int getDbScore(String dbName) {
        if (dbName == null) return 99;
        String name = dbName.toLowerCase();
        if (name.contains("sqlserver")) return 1;
        if (name.contains("mysql")) return 2;
        if (name.contains("oracle")) return 3;
        return 4;
    }

    protected Map<String, Object> collectDataFromAllDbs(ID id) {
        Map<String, Object> dataMap = new HashMap<>();
        for (JpaRepository<T, ID> repo : getAllRepositories()) {
            String dbName = getDbNameByRepository(repo);
            try {
                Optional<T> opt = repo.findById(id);
                dataMap.put(dbName, opt.orElse(null));
            } catch (Exception e) {
                logger.error("Error collecting data from {}: {}", dbName, e.getMessage());
                dataMap.put(dbName, null);
            }
        }
        return dataMap;
    }
}