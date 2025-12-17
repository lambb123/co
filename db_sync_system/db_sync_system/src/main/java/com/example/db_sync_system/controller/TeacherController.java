package com.example.db_sync_system.controller;

import com.example.db_sync_system.dto.CreateTeacherRequest;
import com.example.db_sync_system.entity.Teacher;
import com.example.db_sync_system.service.TeacherSyncService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.example.db_sync_system.dto.ConflictReportDTO;
import com.example.db_sync_system.dto.ResolveConflictRequest;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/teachers")
@CrossOrigin(origins = "http://localhost:5173")
public class TeacherController {

    @Autowired
    private TeacherSyncService teacherService;

    // ==================== 基础CRUD操作 ====================

    /**
     * 获取所有教师（从默认数据库）
     */
    @GetMapping
    public ResponseEntity<List<Teacher>> getAllTeachers() {
        try {
            List<Teacher> teachers = teacherService.findAll();
            return ResponseEntity.ok(teachers);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据教师编号获取教师
     */
    @GetMapping("/{tno}")
    public ResponseEntity<Teacher> getTeacherByTno(@PathVariable String tno) {
        try {
            Teacher teacher = teacherService.findByTno(tno);
            if (teacher != null) {
                return ResponseEntity.ok(teacher);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 创建教师（支持多数据库同步）
     */
    @PostMapping
    public ResponseEntity<Teacher> createTeacher(@RequestBody CreateTeacherRequest request) {
        try {
            Teacher createdTeacher = teacherService.createTeacher(
                    request.getTeacher(),
                    request.getSourceDb()
            );
            return ResponseEntity.ok(createdTeacher);
        } catch (RuntimeException e) {
            // 处理业务异常（如教师编号重复）
            return ResponseEntity.badRequest().body(null);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 更新教师信息（支持多数据库同步）
     */
    @PutMapping("/{tno}")
    public ResponseEntity<Teacher> updateTeacher(
            @PathVariable String tno,
            @RequestBody CreateTeacherRequest request) {
        try {
            Teacher updatedTeacher = teacherService.updateTeacher(
                    tno,
                    request.getTeacher(),
                    request.getSourceDb()
            );
            return ResponseEntity.ok(updatedTeacher);
        } catch (RuntimeException e) {
            // 处理业务异常（如教师不存在）
            return ResponseEntity.badRequest().body(null);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 删除教师（支持多数据库同步）
     */
    @DeleteMapping("/{tno}")
    public ResponseEntity<Void> deleteTeacher(
            @PathVariable String tno,
            @RequestParam String sourceDb) {
        try {
            teacherService.deleteTeacher(tno, sourceDb);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 条件查询 ====================

    /**
     * 根据姓名查询教师
     */
    @GetMapping("/name/{tname}")
    public ResponseEntity<List<Teacher>> getTeachersByName(@PathVariable String tname) {
        try {
            List<Teacher> teachers = teacherService.findByTname(tname);
            return ResponseEntity.ok(teachers);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据院系查询教师
     */
    @GetMapping("/department/{tdept}")
    public ResponseEntity<List<Teacher>> getTeachersByDepartment(@PathVariable String tdept) {
        try {
            List<Teacher> teachers = teacherService.findByTdept(tdept);
            return ResponseEntity.ok(teachers);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据性别查询教师
     */
    @GetMapping("/gender/{tsex}")
    public ResponseEntity<List<Teacher>> getTeachersByGender(@PathVariable String tsex) {
        try {
            List<Teacher> teachers = teacherService.findByTsex(tsex);
            return ResponseEntity.ok(teachers);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据职称查询教师
     */
    @GetMapping("/title/{ttitle}")
    public ResponseEntity<List<Teacher>> getTeachersByTitle(@PathVariable String ttitle) {
        try {
            List<Teacher> teachers = teacherService.findByTtitle(ttitle);
            return ResponseEntity.ok(teachers);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据工资范围查询教师
     */
    @GetMapping("/salary/range")
    public ResponseEntity<List<Teacher>> getTeachersBySalaryRange(
            @RequestParam BigDecimal minSalary,
            @RequestParam BigDecimal maxSalary) {
        try {
            List<Teacher> teachers = teacherService.findBySalaryRange(minSalary, maxSalary);
            return ResponseEntity.ok(teachers);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 数据一致性检查 ====================

    /**
     * 检查教师数据在多库中的一致性
     */
    @GetMapping("/{tno}/consistency")
    public ResponseEntity<String> checkConsistency(@PathVariable String tno) {
        try {
            String result = teacherService.checkConsistency(tno);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 同步操作 ====================

    /**
     * 批量同步所有教师（从源库同步到其他库）
     */
    @PostMapping("/sync/all")
    public ResponseEntity<List<ConflictReportDTO>> syncAllTeachers(@RequestParam String sourceDb) { // ★ 修改返回类型
        try {
            List<ConflictReportDTO> reports = teacherService.syncAllTeachers(sourceDb);
            return ResponseEntity.ok(reports);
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
            teacherService.resolveConflict(request.getId1(), request.getChosenDb());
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
            Object[] statistics = teacherService.getSyncStatistics();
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
            Object[] statistics = teacherService.getTableStatistics();
            return ResponseEntity.ok(statistics);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取教师同步成功率
     */
    @GetMapping("/statistics/success-rate")
    public ResponseEntity<Double> getTeacherSyncSuccessRate() {
        try {
            Double successRate = teacherService.getTeacherSyncSuccessRate();
            return ResponseEntity.ok(successRate);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取教师平均同步耗时
     */
    @GetMapping("/statistics/average-duration")
    public ResponseEntity<Long> getTeacherAverageSyncDuration() {
        try {
            Long averageDuration = teacherService.getTeacherAverageSyncDuration();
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
        return ResponseEntity.ok("Teacher Controller is working properly");
    }
}