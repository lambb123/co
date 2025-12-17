package com.example.db_sync_system.dto;

import com.example.db_sync_system.entity.Course;

public class CreateCourseRequest {
    private Course course;
    private String sourceDb;

    // 默认构造方法
    public CreateCourseRequest() {}

    // 带参数构造方法
    public CreateCourseRequest(Course course, String sourceDb) {
        this.course = course;
        this.sourceDb = sourceDb;
    }

    // Getter 和 Setter 方法
    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public String getSourceDb() {
        return sourceDb;
    }

    public void setSourceDb(String sourceDb) {
        this.sourceDb = sourceDb;
    }
}
