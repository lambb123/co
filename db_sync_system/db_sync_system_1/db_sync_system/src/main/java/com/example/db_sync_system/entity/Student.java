package com.example.db_sync_system.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "Student")
public class Student {

    @Id
    @Column(name = "sno", nullable = false, columnDefinition = "CHAR(10)")
    private String sno;

    @Column(name = "sname", nullable = false, length = 50)
    private String sname;

    @Column(name = "ssex", nullable = false, columnDefinition = "CHAR(1)")
    private String ssex;

    @Column(name = "sage", nullable = false)
    private Integer sage;

    @Column(name = "sdept", nullable = false, length = 50)
    private String sdept;

    public String getSno() {
        return sno;
    }

    public void setSno(String sno) {
        this.sno = sno;
    }

    public String getSname() {
        return sname;
    }

    public void setSname(String sname) {
        this.sname = sname;
    }

    public String getSsex() {
        return ssex;
    }

    public void setSsex(String ssex) {
        this.ssex = ssex;
    }

    public Integer getSage() {
        return sage;
    }

    public void setSage(Integer sage) {
        this.sage = sage;
    }

    public String getSdept() {
        return sdept;
    }

    public void setSdept(String sdept) {
        this.sdept = sdept;
    }
}