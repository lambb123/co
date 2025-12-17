package com.example.db_sync_system.entity;

import jakarta.persistence.*;
import java.util.Objects;

@Entity
@Table(name = "TC")
@IdClass(TCId.class)
public class TC {

    @Id
    @ManyToOne
    // 【修改】JoinColumn 定义改为 VARCHAR(10)，与 Teacher 表保持一致
    @JoinColumn(name = "tno", nullable = false, columnDefinition = "VARCHAR(10)")
    private Teacher teacher;

    @Id
    @ManyToOne
    // 【修改】JoinColumn 定义改为 VARCHAR(10)，与 Course 表保持一致
    @JoinColumn(name = "cno", nullable = false, columnDefinition = "VARCHAR(10)")
    private Course course;

    public Teacher getTeacher() {
        return teacher;
    }

    public void setTeacher(Teacher teacher) {
        this.teacher = teacher;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TC tc = (TC) o;

        // 1. 只比较 ID，且处理 Oracle 空格
        String thisTno = (this.teacher != null && this.teacher.getTno() != null) ? this.teacher.getTno().trim() : null;
        String otherTno = (tc.teacher != null && tc.teacher.getTno() != null) ? tc.teacher.getTno().trim() : null;
        boolean teacherEq = java.util.Objects.equals(thisTno, otherTno);

        String thisCno = (this.course != null && this.course.getCno() != null) ? this.course.getCno().trim() : null;
        String otherCno = (tc.course != null && tc.course.getCno() != null) ? tc.course.getCno().trim() : null;
        boolean courseEq = java.util.Objects.equals(thisCno, otherCno);

        return teacherEq && courseEq;
    }

    @Override
    public int hashCode() {
        String t = (teacher != null && teacher.getTno() != null) ? teacher.getTno().trim() : null;
        String c = (course != null && course.getCno() != null) ? course.getCno().trim() : null;
        return java.util.Objects.hash(t, c);
    }
}