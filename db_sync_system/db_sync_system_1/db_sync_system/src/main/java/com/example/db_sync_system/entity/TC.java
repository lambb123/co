package com.example.db_sync_system.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "TC")
@IdClass(TCId.class) // <--- 【新增】指定复合主键类
public class TC {

    @Id
    @ManyToOne
    @JoinColumn(name = "tno", nullable = false, columnDefinition = "CHAR(10)")  // 添加这行
    private Teacher teacher;

    @Id
    @ManyToOne
    @JoinColumn(name = "cno", nullable = false, columnDefinition = "CHAR(10)")
    private Course course;

    // Getter 和 Setter 保持不变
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
}