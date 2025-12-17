package com.example.db_sync_system.repo.sqlserver; // 注意包名！

import com.example.db_sync_system.entity.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SqlServerTeacherRepository extends JpaRepository<Teacher, String> {
    // 里面什么都不用写，继承了 JpaRepository 就拥有了 save, delete, findAll 等方法
    // --- 【新增查询方法】 ---
    List<Teacher> findByTname(String tname);
    List<Teacher> findByTdept(String tdept);
    List<Teacher> findByTsex(String tsex);
    List<Teacher> findByTtitle(String ttitle);
    List<Teacher> findByTsalaryBetween(java.math.BigDecimal min, java.math.BigDecimal max); // 薪资范围
}