package com.example.db_sync_system.repo.sqlserver; // 注意包名！

import com.example.db_sync_system.dto.StudentTranscriptDTO; // 引入 DTO
import com.example.db_sync_system.entity.SC;
import com.example.db_sync_system.entity.SCId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    // ==================== 新增的多表联合查询 (情形1) ====================

    /**
     * 情形1: 学生查询自己的成绩单
     * 包含：学号、姓名、课程号、课程名、成绩、授课老师
     * 逻辑: SC(成绩) -> Student, SC -> Course, 然后隐式连接 TC(授课) -> Teacher 来获取老师名字
     */
    @Query("SELECT new com.example.db_sync_system.dto.StudentTranscriptDTO(" +
            "  s.sno, s.sname, c.cno, c.cname, sc.grade, t.tname) " +
            "FROM SC sc " +
            "JOIN sc.student s " +
            "JOIN sc.course c, " + // 逗号表示隐式连接(Cross Join)，用于连接下一行的 TC 表
            "TC tc JOIN tc.teacher t " +
            "WHERE tc.course = c " + // 关联条件：确保SC的课和TC的课是同一门
            "AND s.sno = :sno")
    List<StudentTranscriptDTO> findTranscriptBySno(@Param("sno") String sno);
}