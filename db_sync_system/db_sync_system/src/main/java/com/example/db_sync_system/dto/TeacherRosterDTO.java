package com.example.db_sync_system.dto;

public class TeacherRosterDTO {
    private String cno;       // 课程号
    private String cname;     // 课程名
    private String sno;       // 学生学号
    private String sname;     // 学生姓名

    public TeacherRosterDTO(String cno, String cname, String sno, String sname) {
        this.cno = cno;
        this.cname = cname;
        this.sno = sno;
        this.sname = sname;
    }

    // Getters and Setters
    public String getCno() { return cno; }
    public void setCno(String cno) { this.cno = cno; }
    public String getCname() { return cname; }
    public void setCname(String cname) { this.cname = cname; }
    public String getSno() { return sno; }
    public void setSno(String sno) { this.sno = sno; }
    public String getSname() { return sname; }
    public void setSname(String sname) { this.sname = sname; }
}