package com.example.db_sync_system.entity;

import jakarta.persistence.*;
import java.util.Objects;

@Entity
@Table(name = "Course")
public class Course {

    @Id
    // 【修改】将 CHAR(10) 改为 VARCHAR(10)
    @Column(name = "cno", nullable = false, columnDefinition = "VARCHAR(10)")
    private String cno;

    @Column(name = "cname", nullable = false, length = 50)
    private String cname;

    @Column(name = "chours", nullable = false)
    private Integer chours;

    public String getCno() {
        return cno;
    }

    public void setCno(String cno) {
        this.cno = cno;
    }

    public String getCname() {
        return cname;
    }

    public void setCname(String cname) {
        this.cname = cname;
    }

    public Integer getChours() {
        return chours;
    }

    public void setChours(Integer chours) {
        this.chours = chours;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Course course = (Course) o;
        return Objects.equals(cno, course.cno) &&
                Objects.equals(cname, course.cname) &&
                Objects.equals(chours, course.chours);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cno, cname, chours);
    }
}