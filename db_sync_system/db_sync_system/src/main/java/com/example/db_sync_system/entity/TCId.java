package com.example.db_sync_system.entity;

import java.io.Serializable;
import java.util.Objects;

public class TCId implements Serializable {

    // 对应 TC.java 中的 private Teacher teacher;
    private String teacher;

    // 对应 TC.java 中的 private Course course;
    private String course;

    public TCId() {
    }

    public TCId(String teacher, String course) {
        this.teacher = teacher;
        this.course = course;
    }

    public String getTeacher() {
        return teacher;
    }

    public void setTeacher(String teacher) {
        this.teacher = teacher;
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
        TCId tcId = (TCId) o;
        return Objects.equals(teacher, tcId.teacher) &&
                Objects.equals(course, tcId.course);
    }

    @Override
    public int hashCode() {
        return Objects.hash(teacher, course);
    }
}