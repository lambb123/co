package com.example.db_sync_system.controller;

import com.example.db_sync_system.dto.CreateSCRequest;
import com.example.db_sync_system.entity.SC;
import com.example.db_sync_system.service.SCSyncService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.example.db_sync_system.dto.ConflictReportDTO;
import com.example.db_sync_system.dto.ResolveConflictRequest;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/sc")
@CrossOrigin(origins = "http://localhost:5173")
public class SCController {

    @Autowired
    private SCSyncService scService;

    // ==================== 基础CRUD操作 ====================

    /**
     * 获取所有选课记录（从默认数据库）
     */
    @GetMapping
    public ResponseEntity<List<SC>> getAllSC() {
        try {
            List<SC> scList = scService.findAll();
            return ResponseEntity.ok(scList);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据学号和课程号获取选课记录
     */
    @GetMapping("/{sno}/{cno}")
    public ResponseEntity<SC> getSCById(
            @PathVariable String sno,
            @PathVariable String cno) {
        try {
            SC sc = scService.findById(sno, cno);
            if (sc != null) {
                return ResponseEntity.ok(sc);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 创建选课记录（支持多数据库同步）
     */
    @PostMapping
    public ResponseEntity<SC> createSC(@RequestBody CreateSCRequest request) {
        try {
            SC createdSC = scService.createSC(
                    request.getSC(),
                    request.getSourceDb()
            );
            return ResponseEntity.ok(createdSC);
        } catch (RuntimeException e) {
            // 处理业务异常（如选课记录已存在）
            return ResponseEntity.badRequest().body(null);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 更新选课成绩（支持多数据库同步）
     */
    @PutMapping("/{sno}/{cno}")
    public ResponseEntity<SC> updateSC(
            @PathVariable String sno,
            @PathVariable String cno,
            @RequestParam BigDecimal grade,
            @RequestParam String sourceDb) {
        try {
            SC updatedSC = scService.updateSC(sno, cno, grade, sourceDb);
            return ResponseEntity.ok(updatedSC);
        } catch (RuntimeException e) {
            // 处理业务异常（如选课记录不存在）
            return ResponseEntity.badRequest().body(null);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 删除选课记录（支持多数据库同步）
     */
    @DeleteMapping("/{sno}/{cno}")
    public ResponseEntity<Void> deleteSC(
            @PathVariable String sno,
            @PathVariable String cno,
            @RequestParam String sourceDb) {
        try {
            scService.deleteSC(sno, cno, sourceDb);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 条件查询 ====================

    /**
     * 根据学号查询学生的所有选课记录
     */
    @GetMapping("/student/{sno}")
    public ResponseEntity<List<SC>> getSCByStudent(@PathVariable String sno) {
        try {
            List<SC> scList = scService.findByStudentSno(sno);
            return ResponseEntity.ok(scList);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据课程号查询该课程的所有选课记录
     */
    @GetMapping("/course/{cno}")
    public ResponseEntity<List<SC>> getSCByCourse(@PathVariable String cno) {
        try {
            List<SC> scList = scService.findByCourseCno(cno);
            return ResponseEntity.ok(scList);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 数据一致性检查 ====================

    /**
     * 检查选课记录在多库中的一致性
     */
    @GetMapping("/{sno}/{cno}/consistency")
    public ResponseEntity<String> checkConsistency(
            @PathVariable String sno,
            @PathVariable String cno) {
        try {
            String result = scService.checkConsistency(sno, cno);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 同步操作 ====================

    /**
     * 批量同步所有选课记录（从源库同步到其他库）
     */
    @PostMapping("/sync/all")
    public ResponseEntity<List<ConflictReportDTO>> syncAllSC(@RequestParam String sourceDb) { // ★ 修改返回类型
        try {
            List<ConflictReportDTO> reports = scService.syncAllSC(sourceDb);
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
            // SC 需要 id1 (sno) 和 id2 (cno)
            scService.resolveConflict(request.getId1(), request.getId2(), request.getChosenDb());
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
            Object[] statistics = scService.getSyncStatistics();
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
            Object[] statistics = scService.getTableStatistics();
            return ResponseEntity.ok(statistics);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取选课记录同步成功率
     */
    @GetMapping("/statistics/success-rate")
    public ResponseEntity<Double> getSCSyncSuccessRate() {
        try {
            Double successRate = scService.getSCSyncSuccessRate();
            return ResponseEntity.ok(successRate);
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
        return ResponseEntity.ok("SC Controller is working properly");
    }
}