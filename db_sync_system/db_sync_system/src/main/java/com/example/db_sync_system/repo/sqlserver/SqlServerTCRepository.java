package com.example.db_sync_system.repo.sqlserver; // 注意包名！

import com.example.db_sync_system.dto.CourseInfoDTO;    // 引入 DTO
import com.example.db_sync_system.dto.TeacherRosterDTO; // 引入 DTO
import com.example.db_sync_system.entity.TC;
import com.example.db_sync_system.entity.TCId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    // ==================== 新增的多表联合查询 (情形2 & 3) ====================

    /**
     * 情形2: 老师查询自己课的学生名单
     * 包含：课程号、课程名、学生学号、学生姓名
     * 逻辑: TC(老师的课) -> Course, 然后通过 Course 关联 SC(选课) -> Student
     */
    @Query("SELECT new com.example.db_sync_system.dto.TeacherRosterDTO(" +
            "  c.cno, c.cname, s.sno, s.sname) " +
            "FROM TC tc " +
            "JOIN tc.course c, " +
            "SC sc JOIN sc.student s " +
            "WHERE sc.course = c " + // 确保选的是这门课的学生
            "AND tc.teacher.tno = :tno " +
            "ORDER BY c.cno, s.sno")
    List<TeacherRosterDTO> findRosterByTno(@Param("tno") String tno);

    /**
     * 情形3: 查询全校课表信息
     * 包含：课程号、课程名、老师名字、学时
     * 逻辑: TC -> Course, TC -> Teacher
     */
    @Query("SELECT new com.example.db_sync_system.dto.CourseInfoDTO(" +
            "  c.cno, c.cname, t.tname, c.chours) " +
            "FROM TC tc " +
            "JOIN tc.course c " +
            "JOIN tc.teacher t")
    List<CourseInfoDTO> findAllCourseInfos();
}