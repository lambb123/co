package com.example.db_sync_system.controller;

import com.example.db_sync_system.dto.CreateQuestionRequest;
import com.example.db_sync_system.entity.Question;
import com.example.db_sync_system.service.QuestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/questions")
@CrossOrigin(origins = "http://localhost:5173")
public class QuestionController {

    @Autowired
    private QuestionService questionService;

    // 获取所有试题
    @GetMapping
    public ResponseEntity<List<Question>> getAllQuestions() {
        try {
            List<Question> questions = questionService.findAll();
            return ResponseEntity.ok(questions);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    // 根据题目编号获取试题 (参数改为 String)
    @GetMapping("/{questionNo}")
    public ResponseEntity<Question> getQuestionById(@PathVariable String questionNo) {
        try {
            Question question = questionService.findById(questionNo);
            if (question != null) {
                return ResponseEntity.ok(question);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    // 新增试题 (Request body 中现在包含 questionNo)
    @PostMapping
    public ResponseEntity<Question> createQuestion(@RequestBody CreateQuestionRequest request) {
        try {
            Question createdQuestion = questionService.createQuestion(
                    request.getQuestion(),
                    request.getSourceDb()
            );
            return ResponseEntity.ok(createdQuestion);
        } catch (Exception e) {
            // 打印错误日志以便调试
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // 更新试题 (参数改为 String)
    @PutMapping("/{questionNo}")
    public ResponseEntity<Question> updateQuestion(
            @PathVariable String questionNo,
            @RequestBody CreateQuestionRequest request) {
        try {
            Question updatedQuestion = questionService.updateQuestion(
                    questionNo,
                    request.getQuestion(),
                    request.getSourceDb()
            );
            return ResponseEntity.ok(updatedQuestion);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // 删除试题 (参数改为 String)
    @DeleteMapping("/{questionNo}")
    public ResponseEntity<Void> deleteQuestion(
            @PathVariable String questionNo,
            @RequestParam String sourceDb) {
        try {
            questionService.deleteQuestion(questionNo, sourceDb);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/database/{database}")
    public ResponseEntity<List<Question>> getQuestionsFromDatabase(@PathVariable String database) {
        try {
            List<Question> questions = questionService.findAllFromDatabase(database);
            return ResponseEntity.ok(questions);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/{questionNo}/consistency")
    public ResponseEntity<String> checkConsistency(@PathVariable String questionNo) {
        try {
            String result = questionService.checkConsistency(questionNo);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/type/{type}")
    public ResponseEntity<List<Question>> getQuestionsByType(@PathVariable String type) {
        try {
            List<Question> questions = questionService.findByType(type);
            return ResponseEntity.ok(questions);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/difficulty/{difficulty}")
    public ResponseEntity<List<Question>> getQuestionsByDifficulty(@PathVariable String difficulty) {
        try {
            List<Question> questions = questionService.findByDifficulty(difficulty);
            return ResponseEntity.ok(questions);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}