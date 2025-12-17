package com.example.db_sync_system.controller;

import com.example.db_sync_system.dto.CreateStudentRequest;
import com.example.db_sync_system.entity.Student;
import com.example.db_sync_system.service.StudentSyncService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.example.db_sync_system.dto.ConflictReportDTO;
import com.example.db_sync_system.dto.ResolveConflictRequest;

import java.util.List;

@RestController
@RequestMapping("/api/students")
@CrossOrigin(origins = "http://localhost:5173")
public class StudentController {

    @Autowired
    private StudentSyncService studentService;

    // ==================== 基础CRUD操作 ====================

    /**
     * 获取所有学生（从默认数据库）
     */
    @GetMapping
    public ResponseEntity<List<Student>> getAllStudents() {
        try {
            List<Student> students = studentService.findAll();
            return ResponseEntity.ok(students);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据学号获取学生
     */
    @GetMapping("/{sno}")
    public ResponseEntity<Student> getStudentBySno(@PathVariable String sno) {
        try {
            Student student = studentService.findBySno(sno);
            if (student != null) {
                return ResponseEntity.ok(student);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 创建学生（支持多数据库同步）
     */
    @PostMapping
    public ResponseEntity<Student> createStudent(@RequestBody CreateStudentRequest request) {
        try {
            Student createdStudent = studentService.createStudent(
                    request.getStudent(),
                    request.getSourceDb()
            );
            return ResponseEntity.ok(createdStudent);
        } catch (RuntimeException e) {
            // 处理业务异常（如学号重复）
            return ResponseEntity.badRequest().body(null);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 更新学生信息（支持多数据库同步）
     */
    @PutMapping("/{sno}")
    public ResponseEntity<Student> updateStudent(
            @PathVariable String sno,
            @RequestBody CreateStudentRequest request) {
        try {
            Student updatedStudent = studentService.updateStudent(
                    sno,
                    request.getStudent(),
                    request.getSourceDb()
            );
            return ResponseEntity.ok(updatedStudent);
        } catch (RuntimeException e) {
            // 处理业务异常（如学生不存在）
            return ResponseEntity.badRequest().body(null);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 删除学生（支持多数据库同步）
     */
    @DeleteMapping("/{sno}")
    public ResponseEntity<Void> deleteStudent(
            @PathVariable String sno,
            @RequestParam String sourceDb) {
        try {
            studentService.deleteStudent(sno, sourceDb);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 条件查询 ====================

    /**
     * 根据姓名查询学生
     */
    @GetMapping("/name/{sname}")
    public ResponseEntity<List<Student>> getStudentsByName(@PathVariable String sname) {
        try {
            List<Student> students = studentService.findBySname(sname);
            return ResponseEntity.ok(students);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据院系查询学生
     */
    @GetMapping("/department/{sdept}")
    public ResponseEntity<List<Student>> getStudentsByDepartment(@PathVariable String sdept) {
        try {
            List<Student> students = studentService.findBySdept(sdept);
            return ResponseEntity.ok(students);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据性别查询学生
     */
    @GetMapping("/gender/{ssex}")
    public ResponseEntity<List<Student>> getStudentsByGender(@PathVariable String ssex) {
        try {
            List<Student> students = studentService.findBySsex(ssex);
            return ResponseEntity.ok(students);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 数据一致性检查 ====================

    /**
     * 检查学生数据在多库中的一致性
     */
    @GetMapping("/{sno}/consistency")
    public ResponseEntity<String> checkConsistency(@PathVariable String sno) {
        try {
            String result = studentService.checkConsistency(sno);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 同步操作 ====================

    /**
     * 批量同步所有学生（从源库同步到其他库）
     */
    @PostMapping("/sync/all")
    public ResponseEntity<List<ConflictReportDTO>> syncAllStudents(@RequestParam String sourceDb) { // ★ 修改返回类型
        try {
            // 调用 Service 获取冲突报告
            List<ConflictReportDTO> reports = studentService.syncAllStudents(sourceDb);
            return ResponseEntity.ok(reports); // ★ 返回报告数据
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 【新增】冲突解决接口
     */
    @PostMapping("/resolve")
    public ResponseEntity<Void> resolveConflict(@RequestBody ResolveConflictRequest request) {
        try {
            // Student 只需要 id1 (sno)
            studentService.resolveConflict(request.getId1(), request.getChosenDb());
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 统计信息 ====================

    /**
     * 获取同步统计信息
     */
    @GetMapping("/statistics/sync")
    public ResponseEntity<Object[]> getSyncStatistics() {
        try {
            Object[] statistics = studentService.getSyncStatistics();
            return ResponseEntity.ok(statistics);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取表级别统计信息
     */
    @GetMapping("/statistics/table")
    public ResponseEntity<Object[]> getTableStatistics() {
        try {
            Object[] statistics = studentService.getTableStatistics();
            return ResponseEntity.ok(statistics);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取学生同步成功率
     */
    @GetMapping("/statistics/success-rate")
    public ResponseEntity<Double> getStudentSyncSuccessRate() {
        try {
            Double successRate = studentService.getStudentSyncSuccessRate();
            return ResponseEntity.ok(successRate);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取学生平均同步耗时
     */
    @GetMapping("/statistics/average-duration")
    public ResponseEntity<Long> getStudentAverageSyncDuration() {
        try {
            Long averageDuration = studentService.getStudentAverageSyncDuration();
            return ResponseEntity.ok(averageDuration);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 健康检查 ====================

    /**
     * 健康检查端点
     */
    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Student Controller is working properly");
    }
}