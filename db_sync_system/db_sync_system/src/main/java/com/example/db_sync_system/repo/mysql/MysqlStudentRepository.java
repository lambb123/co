package com.example.db_sync_system.repo.mysql; // 注意包名！

import com.example.db_sync_system.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MysqlStudentRepository extends JpaRepository<Student, String> {
    // 里面什么都不用写，继承了 JpaRepository 就拥有了 save, delete, findAll 等方法
    // 在 MysqlStudentRepository, OracleStudentRepository, SqlserverStudentRepository 中都加上：
    List<Student> findBySname(String sname);
    List<Student> findBySdept(String sdept);
    List<Student> findBySsex(String ssex);
}