package com.example.db_sync_system.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "Teacher")
public class Teacher {

    @Id
    @Column(name = "tno", nullable = false, columnDefinition = "CHAR(10)")
    private String tno;

    @Column(name = "tname", nullable = false, length = 50)
    private String tname;

    @Column(name = "tsex", nullable = false, columnDefinition = "CHAR(1)")
    private String tsex;

    @Column(name = "tage", nullable = false)
    private Integer tage;

    @Column(name = "ttitle", nullable = false, length = 30)
    private String ttitle;

    @Column(name = "tsalary", nullable = false, precision = 10, scale = 2)
    private BigDecimal tsalary;

    @Column(name = "tallowance", nullable = false, precision = 8, scale = 2)
    private BigDecimal tallowance;

    @Column(name = "tdept", nullable = false, length = 50)
    private String tdept;

    public String getTno() {
        return tno;
    }

    public void setTno(String tno) {
        this.tno = tno;
    }

    public String getTname() {
        return tname;
    }

    public void setTname(String tname) {
        this.tname = tname;
    }

    public String getTsex() {
        return tsex;
    }

    public void setTsex(String tsex) {
        this.tsex = tsex;
    }

    public Integer getTage() {
        return tage;
    }

    public void setTage(Integer tage) {
        this.tage = tage;
    }

    public String getTtitle() {
        return ttitle;
    }

    public void setTtitle(String ttitle) {
        this.ttitle = ttitle;
    }

    public BigDecimal getTsalary() {
        return tsalary;
    }

    public void setTsalary(BigDecimal tsalary) {
        this.tsalary = tsalary;
    }

    public BigDecimal getTallowance() {
        return tallowance;
    }

    public void setTallowance(BigDecimal tallowance) {
        this.tallowance = tallowance;
    }

    public String getTdept() {
        return tdept;
    }

    public void setTdept(String tdept) {
        this.tdept = tdept;
    }
}