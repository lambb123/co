package com.example.db_sync_system.repo.sqlserver; // 注意包名！

import com.example.db_sync_system.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SqlServerCourseRepository extends JpaRepository<Course, String> {
    // 里面什么都不用写，继承了 JpaRepository 就拥有了 save, delete, findAll 等方法
    // --- 【新增查询方法】 ---
    List<Course> findByCname(String cname);
    List<Course> findByChours(Integer chours);
    List<Course> findByCnameContaining(String keyword); // 模糊查询
    List<Course> findByChoursBetween(Integer minHours, Integer maxHours); // 范围查询
}