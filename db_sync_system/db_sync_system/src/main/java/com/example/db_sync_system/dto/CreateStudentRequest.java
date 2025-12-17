package com.example.db_sync_system.dto;

import com.example.db_sync_system.entity.Student;

public class CreateStudentRequest {
    private Student student;
    private String sourceDb;

    // 默认构造方法
    public CreateStudentRequest() {}

    // 带参数构造方法
    public CreateStudentRequest(Student student, String sourceDb) {
        this.student = student;
        this.sourceDb = sourceDb;
    }

    // Getter 和 Setter 方法
    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public String getSourceDb() {
        return sourceDb;
    }

    public void setSourceDb(String sourceDb) {
        this.sourceDb = sourceDb;
    }
}
