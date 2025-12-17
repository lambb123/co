package com.example.db_sync_system.controller;

import com.example.db_sync_system.dto.CreateTCRequest;
import com.example.db_sync_system.entity.TC;
import com.example.db_sync_system.service.TCSyncService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.example.db_sync_system.dto.ConflictReportDTO;
import com.example.db_sync_system.dto.ResolveConflictRequest;

import java.util.List;

@RestController
@RequestMapping("/api/tc")
@CrossOrigin(origins = "http://localhost:5173")
public class TCController {

    @Autowired
    private TCSyncService tcService;

    // ==================== 基础CRUD操作 ====================

    /**
     * 获取所有授课记录（从默认数据库）
     */
    @GetMapping
    public ResponseEntity<List<TC>> getAllTC() {
        try {
            List<TC> tcList = tcService.findAll();
            return ResponseEntity.ok(tcList);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据教师编号和课程号获取授课记录
     */
    @GetMapping("/{tno}/{cno}")
    public ResponseEntity<TC> getTCById(
            @PathVariable String tno,
            @PathVariable String cno) {
        try {
            TC tc = tcService.findById(tno, cno);
            if (tc != null) {
                return ResponseEntity.ok(tc);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 创建授课记录（支持多数据库同步）
     */
    @PostMapping
    public ResponseEntity<TC> createTC(@RequestBody CreateTCRequest request) {
        try {
            TC createdTC = tcService.createTC(
                    request.getTC(),
                    request.getSourceDb()
            );
            return ResponseEntity.ok(createdTC);
        } catch (RuntimeException e) {
            // 处理业务异常（如授课记录已存在）
            return ResponseEntity.badRequest().body(null);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 删除授课记录（支持多数据库同步）
     */
    @DeleteMapping("/{tno}/{cno}")
    public ResponseEntity<Void> deleteTC(
            @PathVariable String tno,
            @PathVariable String cno,
            @RequestParam String sourceDb) {
        try {
            tcService.deleteTC(tno, cno, sourceDb);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 条件查询 ====================

    /**
     * 根据教师编号查询教师的所有授课记录
     */
    @GetMapping("/teacher/{tno}")
    public ResponseEntity<List<TC>> getTCByTeacher(@PathVariable String tno) {
        try {
            List<TC> tcList = tcService.findByTeacherTno(tno);
            return ResponseEntity.ok(tcList);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据课程号查询该课程的所有授课教师
     */
    @GetMapping("/course/{cno}")
    public ResponseEntity<List<TC>> getTCByCourse(@PathVariable String cno) {
        try {
            List<TC> tcList = tcService.findByCourseCno(cno);
            return ResponseEntity.ok(tcList);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 数据一致性检查 ====================

    /**
     * 检查授课记录在多库中的一致性
     */
    @GetMapping("/{tno}/{cno}/consistency")
    public ResponseEntity<String> checkConsistency(
            @PathVariable String tno,
            @PathVariable String cno) {
        try {
            String result = tcService.checkConsistency(tno, cno);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==================== 同步操作 ====================

    /**
     * 批量同步所有授课记录（从源库同步到其他库）
     */
    @PostMapping("/sync/all")
    public ResponseEntity<List<ConflictReportDTO>> syncAllTC(@RequestParam String sourceDb) { // ★ 修改返回类型
        try {
            List<ConflictReportDTO> reports = tcService.syncAllTC(sourceDb);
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
            tcService.resolveConflict(request.getId1(), request.getId2(), request.getChosenDb());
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
            Object[] statistics = tcService.getSyncStatistics();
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
            Object[] statistics = tcService.getTableStatistics();
            return ResponseEntity.ok(statistics);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取授课记录同步成功率
     */
    @GetMapping("/statistics/success-rate")
    public ResponseEntity<Double> getTCSyncSuccessRate() {
        try {
            Double successRate = tcService.getTCSyncSuccessRate();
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
        return ResponseEntity.ok("TC Controller is working properly");
    }
}