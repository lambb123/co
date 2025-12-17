package com.example.db_sync_system.dto;

import java.math.BigDecimal;

public class StudentTranscriptDTO {
    private String sno;         // 学号
    private String sname;       // 学生姓名
    private String cno;         // 课程号
    private String cname;       // 课程名
    private BigDecimal grade;   // 成绩
    private String tname;       // 授课老师名字

    // 注意：构造函数的参数顺序必须和 Repository 里的查询语句一致
    public StudentTranscriptDTO(String sno, String sname, String cno, String cname, BigDecimal grade, String tname) {
        this.sno = sno;
        this.sname = sname;
        this.cno = cno;
        this.cname = cname;
        this.grade = grade;
        this.tname = tname;
    }

    // Getters 和 Setters
    public String getSno() { return sno; }
    public void setSno(String sno) { this.sno = sno; }
    public String getSname() { return sname; }
    public void setSname(String sname) { this.sname = sname; }
    public String getCno() { return cno; }
    public void setCno(String cno) { this.cno = cno; }
    public String getCname() { return cname; }
    public void setCname(String cname) { this.cname = cname; }
    public BigDecimal getGrade() { return grade; }
    public void setGrade(BigDecimal grade) { this.grade = grade; }
    public String getTname() { return tname; }
    public void setTname(String tname) { this.tname = tname; }
}