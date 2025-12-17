package com.example.db_sync_system.service;

import com.example.db_sync_system.entity.Student;
import com.example.db_sync_system.repo.mysql.MysqlStudentRepository;
import com.example.db_sync_system.repo.oracle.OracleStudentRepository;
import com.example.db_sync_system.repo.sqlserver.SqlserverStudentRepository;
import com.example.db_sync_system.service.AbstractSyncService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
public class StudentSyncService extends AbstractSyncService_final<Student, String> {

    @Autowired
    private MysqlStudentRepository mysqlRepo;
    @Autowired
    private OracleStudentRepository oracleRepo;
    @Autowired
    private SqlserverStudentRepository sqlserverRepo;

    @Override
    protected List<JpaRepository<Student, String>> getAllRepositories() {
        return Arrays.asList(mysqlRepo, oracleRepo, sqlserverRepo);
    }

    @Override
    protected JpaRepository<Student, String> getRepositoryByName(String dbName) {
        switch (dbName.toLowerCase()) {
            case "mysql": return mysqlRepo;
            case "oracle": return oracleRepo;
            case "sqlserver": return sqlserverRepo;
            default: throw new IllegalArgumentException("Unknown DB: " + dbName);
        }
    }

    @Override
    protected String getEntityName() {
        return "Student";
    }

    /**
     * 【关键】简单对象的清洗
     * 只有普通的属性，直接 BeanUtils.copyProperties 即可
     */
    @Override
    protected Student copyForSync(Student source) {
        Student target = new Student();
        BeanUtils.copyProperties(source, target);
        return target;
    }

    // 你可以在这里添加一个 public 的入口方法来触发同步
    // public void triggerSync(String sourceDb) { ... }
}