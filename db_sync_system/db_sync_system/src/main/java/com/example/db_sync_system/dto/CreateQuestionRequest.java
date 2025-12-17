package com.example.db_sync_system.dto;

import com.example.db_sync_system.entity.Question;

import com.example.db_sync_system.entity.Course;




public class CreateQuestionRequest {
    private Question question;
    private String sourceDb;

    // 默认构造方法
    public CreateQuestionRequest() {}

    // 带参数构造方法
    public CreateQuestionRequest(Question question, String sourceDb) {
        this.question = question;
        this.sourceDb = sourceDb;
    }

    // Getter 和 Setter 方法
    public Question getQuestion() {
        return question;
    }

    public void setQuestion(Question question) {
        this.question = question;
    }

    public String getSourceDb() {
        return sourceDb;
    }

    public void setSourceDb(String sourceDb) {
        this.sourceDb = sourceDb;
    }
}


