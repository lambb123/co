package com.example.db_sync_system.service;

import com.example.db_sync_system.entity.Question;
import com.example.db_sync_system.repo.mysql.MySqlQuestionRepository;
import com.example.db_sync_system.repo.oracle.OracleQuestionRepository;
import com.example.db_sync_system.repo.sqlserver.SqlServerQuestionRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Service
public class QuestionService extends AbstractSyncService<Question, String> {

    @Autowired
    private MySqlQuestionRepository mysqlRepo;
    @Autowired
    private OracleQuestionRepository oracleRepo;
    @Autowired
    private SqlServerQuestionRepository sqlServerRepo;

    @Override
    protected List<JpaRepository<Question, String>> getAllRepositories() {
        return Arrays.asList(mysqlRepo, oracleRepo, sqlServerRepo);
    }

    @Override
    protected JpaRepository<Question, String> getRepositoryByName(String dbName) {
        return switch (dbName.toLowerCase()) {
            case "mysql" -> mysqlRepo;
            case "oracle" -> oracleRepo;
            case "sqlserver" -> sqlServerRepo;
            default -> throw new IllegalArgumentException("Invalid source database: " + dbName);
        };
    }

    @Override
    protected String getEntityName() {
        return "Question";
    }

    @Override
    protected String getDbName(JpaRepository<Question, String> repo) {
        if (repo instanceof MySqlQuestionRepository) return "MySQL";
        if (repo instanceof OracleQuestionRepository) return "Oracle";
        if (repo instanceof SqlServerQuestionRepository) return "SQL Server";
        return "Unknown DB";
    }

    // -----------------------------------------------------
    // 核心业务方法
    // -----------------------------------------------------

    @Transactional
    public Question createQuestion(Question question, String sourceDb) {
        long startTime = System.currentTimeMillis();
        String questionNo = question.getQuestionNo();

        // 1. 校验 ID 是否已存在 (非常重要，因为不再是自增了)
        // 简单起见，我们只要在任意一个库里发现了这个编号，就认为是重复的
        if (mysqlRepo.existsById(questionNo) ||
                oracleRepo.existsById(questionNo) ||
                sqlServerRepo.existsById(questionNo)) {
            throw new RuntimeException("题目编号 " + questionNo + " 已存在！请使用其他编号。");
        }

        JpaRepository<Question, String> sourceRepo = getRepositoryByName(sourceDb);
        List<JpaRepository<Question, String>> targetRepos = getTargetRepositories(sourceDb);

        // 2. 在源数据库中保存
        Question savedInSource = sourceRepo.save(question);

        // 3. 循环同步到目标数据库
        for (JpaRepository<Question, String> targetRepo : targetRepos) {
            Question copyForTarget = new Question();
            // 【关键】手动设置 ID，保证三库一致
            copyForTarget.setQuestionNo(questionNo);
            copyForTarget.setContent(savedInSource.getContent());
            copyForTarget.setType(savedInSource.getType());
            copyForTarget.setDifficulty(savedInSource.getDifficulty());

            syncToDatabaseWithLog(getDbName(targetRepo), questionNo, copyForTarget, targetRepo, "CREATE", startTime);
        }

        return savedInSource;
    }

    @Transactional
    public Question updateQuestion(String questionNo, Question updatedQuestion, String sourceDb) {
        long startTime = System.currentTimeMillis();

        JpaRepository<Question, String> sourceRepo = getRepositoryByName(sourceDb);
        Optional<Question> existingQuestion = sourceRepo.findById(questionNo);

        if (existingQuestion.isEmpty()) {
            throw new RuntimeException("Question " + questionNo + " not found in " + sourceDb);
        }

        // 更新源库
        Question questionToSave = existingQuestion.get();
        questionToSave.setContent(updatedQuestion.getContent());
        questionToSave.setType(updatedQuestion.getType());
        questionToSave.setDifficulty(updatedQuestion.getDifficulty());

        Question savedInSource = sourceRepo.save(questionToSave);

        List<JpaRepository<Question, String>> targetRepos = getTargetRepositories(sourceDb);

        // 同步到目标库
        for (JpaRepository<Question, String> targetRepo : targetRepos) {
            Question copyForTarget = new Question();
            copyForTarget.setQuestionNo(questionNo);
            copyForTarget.setContent(savedInSource.getContent());
            copyForTarget.setType(savedInSource.getType());
            copyForTarget.setDifficulty(savedInSource.getDifficulty());

            syncToDatabaseWithLog(getDbName(targetRepo), questionNo, copyForTarget, targetRepo, "UPDATE", startTime);
        }

        return savedInSource;
    }

    @Transactional
    public void deleteQuestion(String questionNo, String sourceDb) {
        long startTime = System.currentTimeMillis();

        JpaRepository<Question, String> sourceRepo = getRepositoryByName(sourceDb);
        List<JpaRepository<Question, String>> targetRepos = getTargetRepositories(sourceDb);

        if (sourceRepo.existsById(questionNo)) {
            sourceRepo.deleteById(questionNo);
        }

        for (JpaRepository<Question, String> targetRepo : targetRepos) {
            deleteFromDatabaseWithLog(getDbName(targetRepo), questionNo, targetRepo, "DELETE", startTime);
        }
    }

    @Transactional
    public void syncAllQuestions(String sourceDb) {
        long startTime = System.currentTimeMillis();

        JpaRepository<Question, String> sourceRepo = getRepositoryByName(sourceDb);
        List<JpaRepository<Question, String>> targetRepos = getTargetRepositories(sourceDb);

        List<Question> allQuestions = sourceRepo.findAll();

        for (Question question : allQuestions) {
            for (JpaRepository<Question, String> targetRepo : targetRepos) {
                Question copyForTarget = new Question();
                copyForTarget.setQuestionNo(question.getQuestionNo());
                copyForTarget.setContent(question.getContent());
                copyForTarget.setType(question.getType());
                copyForTarget.setDifficulty(question.getDifficulty());

                syncToDatabaseWithLog(getDbName(targetRepo), question.getQuestionNo(), copyForTarget, targetRepo, "BATCH_SYNC", startTime);
            }
        }

        logService.logSuccess(
                "BATCH_SYNC",
                getEntityName(),
                null,
                sourceDb,
                String.format("Batch sync completed for %d questions", allQuestions.size()),
                System.currentTimeMillis() - startTime
        );
    }

    // 查询方法参数类型变更
    public Question findById(String id) { return mysqlRepo.findById(id).orElse(null); }
    public List<Question> findAll() { return mysqlRepo.findAll(); }
    public List<Question> findByType(String type) {
        return mysqlRepo.findAll().stream().filter(q -> type.equals(q.getType())).toList();
    }
    public List<Question> findByDifficulty(String difficulty) {
        return mysqlRepo.findAll().stream().filter(q -> difficulty.equals(q.getDifficulty())).toList();
    }
    public Question findByIdFromDatabase(String id, String database) {
        return getRepositoryByName(database).findById(id).orElse(null);
    }
    public List<Question> findAllFromDatabase(String database) {
        return getRepositoryByName(database).findAll();
    }

    public String checkConsistency(String id) {
        StringBuilder result = new StringBuilder();
        result.append("Consistency check for Question No: ").append(id).append("\n");
        List<JpaRepository<Question, String>> repositories = getAllRepositories();
        Question firstQuestion = null;
        boolean consistent = true;
        for (JpaRepository<Question, String> repo : repositories) {
            Optional<Question> questionOpt = repo.findById(id);
            String dbName = getDbName(repo);
            if (questionOpt.isPresent()) {
                Question question = questionOpt.get();
                result.append(dbName).append(": EXISTS - ").append(question.getContent()).append("\n");
                if (firstQuestion == null) firstQuestion = question;
                else if (!firstQuestion.getContent().equals(question.getContent())) {
                    consistent = false;
                    result.append("WARNING: Inconsistency!\n");
                }
            } else {
                result.append(dbName).append(": NOT FOUND\n");
                consistent = false;
            }
        }
        result.append("Overall: ").append(consistent ? "CONSISTENT" : "INCONSISTENT");
        return result.toString();
    }

    public Object[] getSyncStatistics() { return logService.getSyncStatistics(); }
    public List<Object> getRecentLogs() { return List.of(); }
}