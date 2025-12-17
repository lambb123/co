package com.example.db_sync_system.repo.sqlserver; // 注意包名！

import com.example.db_sync_system.entity.TCId;
import com.example.db_sync_system.entity.TC;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SqlServerTCRepository extends JpaRepository<TC, TCId> {
    // 里面什么都不用写，继承了 JpaRepository 就拥有了 save, delete, findAll 等方法
    // 在三个 TCRepository 接口中添加：
    // 根据教师编号查询授课记录
    List<TC> findByTeacherTno(String tno);

    // 根据课程号查询授课记录
    List<TC> findByCourseCno(String cno);

    // 根据教师和课程查询（虽然 findById 也能查，但这个语义更直观）
    Optional<TC> findByTeacherTnoAndCourseCno(String tno, String cno);
}