package com.example.db_sync_system.entity;

import jakarta.persistence.*;
import java.util.Objects;


@Entity
@Table(name = "Student")
public class Student {

    @Id
    // 【修改】将 CHAR(10) 改为 VARCHAR(10)
    @Column(name = "sno", nullable = false, columnDefinition = "VARCHAR(10)")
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Student student = (Student) o;
        return Objects.equals(sno, student.sno) &&
                Objects.equals(sname, student.sname) &&
                Objects.equals(ssex, student.ssex) &&
                Objects.equals(sage, student.sage) &&
                Objects.equals(sdept, student.sdept);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sno, sname, ssex, sage, sdept);
    }
}