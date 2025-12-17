package com.example.db_sync_system.repo.oracle;

import com.example.db_sync_system.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OracleStudentRepository extends JpaRepository<Student, String> {
    // 在 MysqlStudentRepository, OracleStudentRepository, SqlserverStudentRepository 中都加上：
    List<Student> findBySname(String sname);
    List<Student> findBySdept(String sdept);
    List<Student> findBySsex(String ssex);
}
