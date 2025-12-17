package com.example.db_sync_system.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.Objects;

@Entity
@Table(name = "SC")
@IdClass(SCId.class)
public class SC {

    @Id
    @ManyToOne
    // 【修改】JoinColumn 定义改为 VARCHAR(10)，与 Student 表保持一致
    @JoinColumn(name = "sno", nullable = false, columnDefinition = "VARCHAR(10)")
    private Student student;

    @Id
    @ManyToOne
    // 【修改】JoinColumn 定义改为 VARCHAR(10)，与 Course 表保持一致
    @JoinColumn(name = "cno", nullable = false, columnDefinition = "VARCHAR(10)")
    private Course course;

    @Column(name = "grade", precision = 4, scale = 1)
    private BigDecimal grade;

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public BigDecimal getGrade() {
        return grade;
    }

    public void setGrade(BigDecimal grade) {
        this.grade = grade;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SC sc = (SC) o;

        // 1. 只比较 ID，且处理 Oracle 空格
        String thisSno = (this.student != null && this.student.getSno() != null) ? this.student.getSno().trim() : null;
        String otherSno = (sc.student != null && sc.student.getSno() != null) ? sc.student.getSno().trim() : null;
        boolean studentEq = java.util.Objects.equals(thisSno, otherSno);

        String thisCno = (this.course != null && this.course.getCno() != null) ? this.course.getCno().trim() : null;
        String otherCno = (sc.course != null && sc.course.getCno() != null) ? sc.course.getCno().trim() : null;
        boolean courseEq = java.util.Objects.equals(thisCno, otherCno);

        // 2. 成绩比较 (忽略精度)
        boolean gradeEq;
        if (this.grade == null && sc.grade == null) gradeEq = true;
        else if (this.grade != null && sc.grade != null) gradeEq = this.grade.compareTo(sc.grade) == 0;
        else gradeEq = false;

        return studentEq && courseEq && gradeEq;
    }

    @Override
    public int hashCode() {
        // 仅使用修剪过的 ID 生成 Hash
        String s = (student != null && student.getSno() != null) ? student.getSno().trim() : null;
        String c = (course != null && course.getCno() != null) ? course.getCno().trim() : null;
        return java.util.Objects.hash(s, c);
    }
}