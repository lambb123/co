package com.example.db_sync_system.repo.sqlserver; // 注意包名！

import com.example.db_sync_system.entity.SC;
import com.example.db_sync_system.entity.SCId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SqlServerSCRepository extends JpaRepository<SC, SCId> {
    // 里面什么都不用写，继承了 JpaRepository 就拥有了 save, delete, findAll 等方法
    // 在三个 SCRepository 接口中添加：
    // 根据学号查询选课记录
    List<SC> findByStudentSno(String sno);

    // 根据课程号查询选课记录
    List<SC> findByCourseCno(String cno);

    // 根据学号和课程号查询（虽然findById也能做，但这个语义更清晰）
    Optional<SC> findByStudentSnoAndCourseCno(String sno, String cno);
}