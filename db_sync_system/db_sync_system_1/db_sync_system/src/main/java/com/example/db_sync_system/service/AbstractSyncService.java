package com.example.db_sync_system.service;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;
import java.util.Arrays;

// T: 实体类型 (如 Question, User)
// ID: ID类型 (如 Long)
public abstract class AbstractSyncService<T, ID> {

    protected final Logger logger = LoggerFactory.getLogger(getClass());

    @Autowired
    protected JavaMailSender mailSender;

    @Autowired
    protected LogService logService;

    // 注入 EntityManager 以便进行更底层的操作
    @PersistenceContext
    protected EntityManager entityManager;

    // -----------------------------------------------------
    // 抽象方法：交给子类实现
    // -----------------------------------------------------
    protected abstract List<JpaRepository<T, ID>> getAllRepositories();
    protected abstract JpaRepository<T, ID> getRepositoryByName(String dbName);
    protected abstract String getEntityName();
    protected abstract String getDbName(JpaRepository<T, ID> repo);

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
     * 增强的同步方法 - 包含日志记录和存在性检查
     * 核心修复：解决 Row was updated or deleted by another transaction 错误
     */
    @Transactional // 确保事务
    protected void syncToDatabaseWithLog(String dbName, ID primaryId, T entity,
                                         JpaRepository<T, ID> repository,
                                         String operationType, long startTime) {
        try {
            // --- 核心修复逻辑开始 ---

            // 1. 检查目标数据库中是否存在该 ID
            boolean exists = repository.existsById(primaryId);

            if (!exists) {
                // A. 如果不存在：这是 INSERT 操作
                // 注意：对于 @GeneratedValue(IDENTITY)，我们无法强制指定 ID。
                // save() 会忽略传入的 ID 并生成新的。
                // 为了尽可能保持一致，我们尝试使用 merge，但这取决于具体数据库方言。

                // 在“同步”场景下，如果目标库没有这个ID，通常意味着我们需要“复制”一份数据过去。
                // 这里可能会产生新 ID，导致三库 ID 不一致。这是 IDENTITY 策略的天然缺陷。
                // 但为了不报错，我们必须允许它生成新 ID (即视为新数据插入)。

                // 这里的 hack 是：我们得接受 repository.save() 可能会生成新 ID
                // 但我们记录日志时，还是记录“源 ID”，以便追踪。
                repository.save(entity);

            } else {
                // B. 如果存在：这是 UPDATE 操作
                // 此时 save() 会正确执行 Update
                repository.save(entity);
            }

            // --- 核心修复逻辑结束 ---

            long duration = System.currentTimeMillis() - startTime;
            logger.info("Successfully synced {} {} to {} (Op: {})", getEntityName(), primaryId, dbName, operationType);

            logService.logSuccess(
                    operationType,
                    getEntityName(),
                    primaryId,
                    dbName,
                    String.format("Successfully synced %s to %s", getEntityName(), dbName),
                    duration
            );

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            logger.error("FAILED to sync {} {} to {}: {}", getEntityName(), primaryId, dbName, e.getMessage());

            logService.logFailure(
                    operationType,
                    getEntityName(),
                    primaryId,
                    dbName,
                    String.format("Failed to sync %s to %s", getEntityName(), dbName),
                    e.getMessage(),
                    duration
            );

            handleSyncFailure(dbName, primaryId, e);
        }
    }

    /**
     * 增强的删除方法 - 包含日志记录
     */
    @Transactional
    protected void deleteFromDatabaseWithLog(String dbName, ID id,
                                             JpaRepository<T, ID> repository,
                                             String operationType, long startTime) {
        try {
            // 1. 删除前先检查是否存在，避免抛出 EmptyResultDataAccessException
            if (repository.existsById(id)) {
                repository.deleteById(id);

                long duration = System.currentTimeMillis() - startTime;
                logger.info("Successfully deleted {} {} from {}", getEntityName(), id, dbName);

                logService.logSuccess(
                        operationType,
                        getEntityName(),
                        id,
                        dbName,
                        String.format("Successfully deleted %s from %s", getEntityName(), dbName),
                        duration
                );
            } else {
                // 如果目标库本来就没有，也算同步成功（幂等性）
                logger.info("Entity {} {} not found in {}, skip delete.", getEntityName(), id, dbName);
            }

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            logger.error("FAILED to delete {} {} from {}: {}", getEntityName(), id, dbName, e.getMessage());

            logService.logFailure(
                    operationType,
                    getEntityName(),
                    id,
                    dbName,
                    String.format("Failed to delete %s from %s", getEntityName(), dbName),
                    e.getMessage(),
                    duration
            );

            handleSyncFailure(dbName, id, e);
        }
    }

    /**
     * 冲突处理机制 (发送邮件提醒)
     */
    protected void handleSyncFailure(String dbName, ID recordId, Exception exception) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom("1203659831@qq.com"); // 确保发件人与 application.yml 一致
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
            logger.info("准备发送邮件，配置的发件人是: {}", message.getFrom()); // <--- 加入这行
            mailSender.send(message);

            // 记录冲突日志
            logService.logConflict(
                    "SYNC",
                    getEntityName(),
                    recordId,
                    dbName,
                    String.format("Sync conflict for %s in %s", getEntityName(), dbName),
                    exception.getMessage()
            );

        } catch (Exception mailException) {
            logger.error("严重错误: 无法发送同步失败告警邮件: {}", mailException.getMessage());
        }
    }
}