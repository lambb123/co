package com.example.db_sync_system.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "Course")
public class Course {

    @Id
    @Column(name = "cno", nullable = false, columnDefinition = "CHAR(10)")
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
}