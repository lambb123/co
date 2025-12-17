package com.example.db_sync_system.dto;

import com.example.db_sync_system.entity.Teacher;

public class CreateTeacherRequest {
    private Teacher teacher;
    private String sourceDb;

    // 默认构造方法
    public CreateTeacherRequest() {}

    // 带参数构造方法
    public CreateTeacherRequest(Teacher teacher, String sourceDb) {
        this.teacher  = teacher;
        this.sourceDb = sourceDb;
    }

    // Getter 和 Setter 方法
    public Teacher getTeacher() {
        return teacher;
    }

    public void setTeacher(Teacher Teacher) {
        this.teacher = teacher;
    }

    public String getSourceDb() {
        return sourceDb;
    }

    public void setSourceDb(String sourceDb) {
        this.sourceDb = sourceDb;
    }
}
