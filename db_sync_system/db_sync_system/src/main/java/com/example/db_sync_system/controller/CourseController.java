package com.example.db_sync_system.controller;

import com.example.db_sync_system.dto.CreateCourseRequest;
import com.example.db_sync_system.dto.ResolveConflictRequest;
import com.example.db_sync_system.entity.Course;
import com.example.db_sync_system.service.CourseSyncService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.example.db_sync_system.dto.ConflictReportDTO;
import com.example.db_sync_system.dto.ResolveConflictRequest;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
@CrossOrigin(origins = "http://localhost:5173")
public class CourseController {

    @Autowired
    private CourseSyncService courseService;

    // ==================== 基础CRUD操作 ====================

    /**
     * 获取所有课程（从默认数据库）
     */
    @GetMapping
    public ResponseEntity<List<Course>> getAllCourses() {
        try {
            List<Course> courses = courseService.findAll();
            return ResponseEntity.ok(courses);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据课程编号获取课程
     */
    @GetMapping("/{cno}")
    public ResponseEntity<Course> getCourseByCno(@PathVariable String cno) {
        try {
            Course course = courseService.findByCno(cno);
            if (course != null) {
                return ResponseEntity.ok(course);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 创建课程（支持多数据库同步）
     */
    @PostMapping
    public ResponseEntity<Course> createCourse(@RequestBody CreateCourseRequest request) {
        try {
            Course createdCourse = courseService.createCourse(
                    request.getCourse(),
                    request.getSourceDb()
            );
            return ResponseEntity.ok(createdCourse);
        } catch (RuntimeException e) {
            // 处理业务异常（如课程编号重复）
            return ResponseEntity.badRequest().body(null);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 更新课程信息（支持多数据库同步）
     */
    @PutMapping("/{cno}")
    public ResponseEntity<Course> updateCourse(
            @PathVariable String cno,
            @RequestBody CreateCourseRequest request) {
        try {
            Course updatedCourse = courseService.updateCourse(
                    cno,
                    request.getCourse(),
                    request.getSourceDb()
            );
            return ResponseEntity.ok(updatedCourse);
        } catch (RuntimeException e) {
            // 处理业务异常（如课程不存在）
            return ResponseEntity.badRequest().body(null);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 删除课程（支持多数据库同步）
     */
    @DeleteMapping("/{cno}")
    public ResponseEntity<Void> deleteCourse(
            @PathVariable String cno,
            @RequestParam String sourceDb) {
        try {
            courseService.deleteCourse(cno, sourceDb);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 条件查询 ====================

    /**
     * 根据课程名称查询课程
     */
    @GetMapping("/name/{cname}")
    public ResponseEntity<List<Course>> getCoursesByName(@PathVariable String cname) {
        try {
            List<Course> courses = courseService.findByCname(cname);
            return ResponseEntity.ok(courses);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据学时查询课程
     */
    @GetMapping("/hours/{chours}")
    public ResponseEntity<List<Course>> getCoursesByHours(@PathVariable Integer chours) {
        try {
            List<Course> courses = courseService.findByChours(chours);
            return ResponseEntity.ok(courses);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据课程名称关键词查询课程
     */
    @GetMapping("/search/{keyword}")
    public ResponseEntity<List<Course>> searchCoursesByName(@PathVariable String keyword) {
        try {
            List<Course> courses = courseService.findByCnameContaining(keyword);
            return ResponseEntity.ok(courses);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据学时范围查询课程
     */
    @GetMapping("/hours/range")
    public ResponseEntity<List<Course>> getCoursesByHoursRange(
            @RequestParam Integer minHours,
            @RequestParam Integer maxHours) {
        try {
            List<Course> courses = courseService.findByChoursRange(minHours, maxHours);
            return ResponseEntity.ok(courses);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 批量操作 ====================

    /**
     * 批量创建课程
     */
    @PostMapping("/batch")
    public ResponseEntity<Void> batchCreateCourses(
            @RequestBody List<Course> courses,
            @RequestParam String sourceDb) {
        try {
            courseService.batchCreateCourses(courses, sourceDb);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 数据一致性检查 ====================

    /**
     * 检查课程数据在多库中的一致性
     */
    @GetMapping("/{cno}/consistency")
    public ResponseEntity<String> checkConsistency(@PathVariable String cno) {
        try {
            String result = courseService.checkConsistency(cno);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 同步操作 ====================

    /**
     * 批量同步所有课程（从源库同步到其他库）
     */
    @PostMapping("/sync/all")
    public ResponseEntity<List<ConflictReportDTO>> syncAllCourses(@RequestParam String sourceDb) { // ★ 修改返回类型
        try {
            List<ConflictReportDTO> reports = courseService.syncAllCourses(sourceDb);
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
            courseService.resolveConflict(request.getId1(), request.getChosenDb());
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
            Object[] statistics = courseService.getSyncStatistics();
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
            Object[] statistics = courseService.getTableStatistics();
            return ResponseEntity.ok(statistics);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取课程同步成功率
     */
    @GetMapping("/statistics/success-rate")
    public ResponseEntity<Double> getCourseSyncSuccessRate() {
        try {
            Double successRate = courseService.getCourseSyncSuccessRate();
            return ResponseEntity.ok(successRate);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取课程平均同步耗时
     */
    @GetMapping("/statistics/average-duration")
    public ResponseEntity<Long> getCourseAverageSyncDuration() {
        try {
            Long averageDuration = courseService.getCourseAverageSyncDuration();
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
        return ResponseEntity.ok("Course Controller is working properly");
    }
}