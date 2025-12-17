package com.example.db_sync_system.entity;

import jakarta.persistence.*;

/**
 * 试题实体类：使用 questionNo (题目编号) 作为主键
 */
@Entity
@Table(name = "t_question")
public class Question {

    @Id
    @Column(name = "question_no", nullable = false, length = 50)
    private String questionNo; // 题目编号 (例如: "Q2025001")

    @Lob
    private String content; // 试题内容

    private String type;    // 试题类型
    private String difficulty; // 难度

    // --- Getter 和 Setter ---

    public String getQuestionNo() {
        return questionNo;
    }

    public void setQuestionNo(String questionNo) {
        this.questionNo = questionNo;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }
}