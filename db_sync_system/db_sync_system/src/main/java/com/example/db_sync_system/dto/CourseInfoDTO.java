package com.example.db_sync_system.dto;

public class CourseInfoDTO {
    private String cno;         // 课程号
    private String cname;       // 课程名
    private String tname;       // 老师名字
    private Integer chours;     // 学时

    public CourseInfoDTO(String cno, String cname, String tname, Integer chours) {
        this.cno = cno;
        this.cname = cname;
        this.tname = tname;
        this.chours = chours;
    }

    // Getters and Setters
    public String getCno() { return cno; }
    public void setCno(String cno) { this.cno = cno; }
    public String getCname() { return cname; }
    public void setCname(String cname) { this.cname = cname; }
    public String getTname() { return tname; }
    public void setTname(String tname) { this.tname = tname; }
    public Integer getChours() { return chours; }
    public void setChours(Integer chours) { this.chours = chours; }
}