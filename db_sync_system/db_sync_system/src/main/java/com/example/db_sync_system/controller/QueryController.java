package com.example.db_sync_system.controller;

import com.example.db_sync_system.dto.CourseInfoDTO;
import com.example.db_sync_system.dto.StudentTranscriptDTO;
import com.example.db_sync_system.dto.TeacherRosterDTO;
import com.example.db_sync_system.repo.sqlserver.SqlServerSCRepository;
import com.example.db_sync_system.repo.sqlserver.SqlServerTCRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/query")
@CrossOrigin(origins = "http://localhost:5173") // 允许前端跨域
public class QueryController {

    @Autowired
    private SqlServerSCRepository scRepository;

    @Autowired
    private SqlServerTCRepository tcRepository;

    // ==========================================
    // 情形 1: 学生查询自己的成绩单
    // GET /api/query/student/{sno}/transcript
    // ==========================================
    @GetMapping("/student/{sno}/transcript")
    public ResponseEntity<List<StudentTranscriptDTO>> getStudentTranscript(@PathVariable String sno) {
        try {
            List<StudentTranscriptDTO> list = scRepository.findTranscriptBySno(sno);
            return ResponseEntity.ok(list);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==========================================
    // 情形 2: 老师查询自己课的学生名单
    // GET /api/query/teacher/{tno}/roster
    // ==========================================
    @GetMapping("/teacher/{tno}/roster")
    public ResponseEntity<List<TeacherRosterDTO>> getTeacherRoster(@PathVariable String tno) {
        try {
            List<TeacherRosterDTO> list = tcRepository.findRosterByTno(tno);
            return ResponseEntity.ok(list);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // ==========================================
    // 情形 3: 查询全校课表信息
    // GET /api/query/courses/all
    // ==========================================
    @GetMapping("/courses/all")
    public ResponseEntity<List<CourseInfoDTO>> getAllCourses() {
        try {
            List<CourseInfoDTO> list = tcRepository.findAllCourseInfos();
            return ResponseEntity.ok(list);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }
}