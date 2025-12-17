package com.example.db_sync_system.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "SC")
@IdClass(SCId.class) // <--- 【新增】指定复合主键类
public class SC {

    @Id
    @ManyToOne
    @JoinColumn(name = "sno", nullable = false, columnDefinition = "CHAR(10)")  // 添加这行
    private Student student;

    @Id
    @ManyToOne
    @JoinColumn(name = "cno", nullable = false, columnDefinition = "CHAR(10)")  // 添加这行
    private Course course;

    @Column(name = "grade", precision = 4, scale = 1)
    private BigDecimal grade;

    // Getter 和 Setter 保持不变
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
}