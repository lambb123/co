package com.example.db_sync_system.entity;

import java.io.Serializable;
import java.util.Objects;

public class SCId implements Serializable {

    // 对应 SC.java 中的 private Student student;
    // 类型使用 Student 的主键类型 (String)
    private String student;

    // 对应 SC.java 中的 private Course course;
    // 类型使用 Course 的主键类型 (String)
    private String course;

    public SCId() {
    }

    public SCId(String student, String course) {
        this.student = student;
        this.course = course;
    }

    public String getStudent() {
        return student;
    }

    public void setStudent(String student) {
        this.student = student;
    }

    public String getCourse() {
        return course;
    }

    public void setCourse(String course) {
        this.course = course;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SCId scId = (SCId) o;
        return Objects.equals(student, scId.student) &&
                Objects.equals(course, scId.course);
    }

    @Override
    public int hashCode() {
        return Objects.hash(student, course);
    }
}