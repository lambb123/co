package com.example.db_sync_system.service;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

// T: 实体类型, ID: 主键类型
public abstract class AbstractSyncService_final<T, ID> {

    protected final Logger logger = LoggerFactory.getLogger(getClass());

    @Autowired
    protected JavaMailSender mailSender;

    // 更新为新的日志服务
    @Autowired
    protected new_LogService newLogService;

    // -----------------------------------------------------
    // 抽象方法：交给子类实现
    // -----------------------------------------------------
    protected abstract List<JpaRepository<T, ID>> getAllRepositories();
    protected abstract JpaRepository<T, ID> getRepositoryByName(String dbName);
    protected abstract String getEntityName();

    /**
     * 【新增关键方法】
     * 用于解决跨库同步时的实体"清洗"问题。
     * 从源库查出来的对象（sourceEntity）带有源库的 Session 缓存和代理。
     * 直接存入目标库会报错。子类必须实现此方法，返回一个"干净"的对象。
     */
    protected abstract T copyForSync(T sourceEntity);

    // -----------------------------------------------------
    // 核心工具方法
    // -----------------------------------------------------

    protected List<JpaRepository<T, ID>> getTargetRepositories(String sourceDb) {
        JpaRepository<T, ID> sourceRepo = getRepositoryByName(sourceDb);
        return getAllRepositories().stream()
                .filter(repo -> !repo.equals(sourceRepo))
                .collect(Collectors.toList());
    }

    /**
     * 核心同步逻辑
     */
    @Transactional
    public void syncToDatabaseWithLog(String targetDbName, ID primaryId, T sourceEntity,
                                      String operationType, long startTime) {
        JpaRepository<T, ID> targetRepo = getRepositoryByName(targetDbName);
        try {
            // 1. 检查目标库是否存在
            boolean exists = targetRepo.existsById(primaryId);

            // 2. 【关键】清洗对象
            // 不管是 Insert 还是 Update，我们都使用 copyForSync 生成一个干净的对象
            // 避免将 MySQL 的代理对象直接传给 Oracle
            T entityToSave = copyForSync(sourceEntity);

            if (!exists) {
                // Insert
                targetRepo.save(entityToSave);
            } else {
                // Update
                // 对于简单对象，直接 save 也可以覆盖。
                // 如果需要更精细的更新（比如只更新非空字段），可以在 copyForSync 里处理，或者先 findById 再 copy
                targetRepo.save(entityToSave);
            }

            long duration = System.currentTimeMillis() - startTime;
            logger.info("Successfully synced {} {} to {} (Op: {})", getEntityName(), primaryId, targetDbName, operationType);

            // 更新为新的日志服务 - 记录成功日志
            newLogService.logSuccess(
                    operationType,
                    getEntityName(),
                    primaryId.toString(), // 确保复合主键转 String
                    "system", // 源数据库（在子类中可能需要具体指定）
                    targetDbName,
                    String.format("Successfully synced %s to %s", getEntityName(), targetDbName),
                    "system", // 操作者
                    duration
            );

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            logger.error("FAILED to sync {} {} to {}: {}", getEntityName(), primaryId, targetDbName, e.getMessage());

            // 更新为新的日志服务 - 记录失败日志
            newLogService.logFailure(
                    operationType,
                    getEntityName(),
                    primaryId.toString(),
                    "system", // 源数据库
                    targetDbName,
                    String.format("Failed to sync %s to %s", getEntityName(), targetDbName),
                    "system", // 操作者
                    duration
            );

            handleSyncFailure(targetDbName, primaryId, e);
        }
    }

    /**
     * 删除同步逻辑
     */
    @Transactional
    public void deleteFromDatabaseWithLog(String targetDbName, ID primaryId,
                                          String operationType, long startTime) {
        JpaRepository<T, ID> targetRepo = getRepositoryByName(targetDbName);
        try {
            // 1. 删除前先检查是否存在，避免抛出 EmptyResultDataAccessException
            if (targetRepo.existsById(primaryId)) {
                targetRepo.deleteById(primaryId);

                long duration = System.currentTimeMillis() - startTime;
                logger.info("Successfully deleted {} {} from {}", getEntityName(), primaryId, targetDbName);

                // 更新为新的日志服务 - 记录成功删除日志
                newLogService.logSuccess(
                        operationType,
                        getEntityName(),
                        primaryId.toString(),
                        "system", // 源数据库
                        targetDbName,
                        String.format("Successfully deleted %s from %s", getEntityName(), targetDbName),
                        "system", // 操作者
                        duration
                );
            } else {
                // 如果目标库本来就没有，也算同步成功（幂等性）
                logger.info("Entity {} {} not found in {}, skip delete.", getEntityName(), primaryId, targetDbName);

                // 记录跳过删除的日志
                newLogService.logSuccess(
                        operationType,
                        getEntityName(),
                        primaryId.toString(),
                        "system", // 源数据库
                        targetDbName,
                        String.format("Entity not found in %s, skip delete", targetDbName),
                        "system", // 操作者
                        System.currentTimeMillis() - startTime
                );
            }

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            logger.error("FAILED to delete {} {} from {}: {}", getEntityName(), primaryId, targetDbName, e.getMessage());

            // 更新为新的日志服务 - 记录删除失败日志
            newLogService.logFailure(
                    operationType,
                    getEntityName(),
                    primaryId.toString(),
                    "system", // 源数据库
                    targetDbName,
                    String.format("Failed to delete %s from %s", getEntityName(), targetDbName),
                    "system", // 操作者
                    duration
            );

            handleSyncFailure(targetDbName, primaryId, e);
        }
    }

    /**
     * 冲突处理机制 (发送邮件提醒)
     */
    protected void handleSyncFailure(String dbName, ID recordId, Exception exception) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom("1203659831@qq.com");
            message.setTo("2639486524@qq.com");
            message.setSubject("[DB Sync Failure Alert] - " + dbName);
            message.setText(String.format(
                    "数据库同步失败告警:\n\n" +
                            "失败数据库: %s\n" +
                            "记录 ID: %s\n" +
                            "实体: %s\n" +
                            "错误信息: %s\n\n" +
                            "请登录管理面板，检查并手动修复冲突。",
                    dbName, recordId.toString(), getEntityName(), exception.getMessage()
            ));
            logger.info("准备发送邮件，配置的发件人是: {}", message.getFrom());
            mailSender.send(message);

            // 更新为新的日志服务 - 记录冲突日志
            newLogService.logConflict(
                    "SYNC",
                    getEntityName(),
                    recordId.toString(),
                    "system", // 源数据库
                    dbName,
                    String.format("Sync conflict for %s in %s", getEntityName(), dbName),
                    "system" // 操作者
            );

        } catch (Exception mailException) {
            logger.error("严重错误: 无法发送同步失败告警邮件: {}", mailException.getMessage());

            // 记录邮件发送失败的日志
            newLogService.logFailure(
                    "EMAIL_SEND",
                    "System",
                    recordId.toString(),
                    "system",
                    dbName,
                    "Failed to send sync failure email",
                    "system",
                    null
            );
        }
    }

    // -----------------------------------------------------
    // 新增的日志方法 - 供子类调用
    // -----------------------------------------------------

    /**
     * 记录成功日志（供子类调用）
     */
    protected void logSuccess(String operationType, String entityName, String entityId,
                              String sourceDb, String targetDb, String message,
                              String operator, Long duration) {
        newLogService.logSuccess(operationType, entityName, entityId,
                sourceDb, targetDb, message, operator, duration);
    }

    /**
     * 记录失败日志（供子类调用）
     */
    protected void logFailure(String operationType, String entityName, String entityId,
                              String sourceDb, String targetDb, String message,
                              String operator, Long duration) {
        newLogService.logFailure(operationType, entityName, entityId,
                sourceDb, targetDb, message, operator, duration);
    }

    /**
     * 记录冲突日志（供子类调用）
     */
    protected void logConflict(String operationType, String entityName, String entityId,
                               String sourceDb, String targetDb, String message,
                               String operator) {
        newLogService.logConflict(operationType, entityName, entityId,
                sourceDb, targetDb, message, operator);
    }

    /**
     * 记录批量操作日志（供子类调用）
     */
    protected void logBatchOperation(String operation, String tableName, String sourceDb,
                                     String targetDb, String status, String message,
                                     String operator, Long syncDuration, Integer recordCount) {
        newLogService.logBatchOperation(operation, tableName, sourceDb, targetDb,
                status, message, operator, syncDuration, recordCount);
    }
}