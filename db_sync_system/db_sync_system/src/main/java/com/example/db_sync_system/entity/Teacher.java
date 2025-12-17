package com.example.db_sync_system.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.Objects;

@Entity
@Table(name = "Teacher")
public class Teacher {

    @Id
    // 【修改】将 CHAR(10) 改为 VARCHAR(10)，避免 Oracle 自动填充空格
    @Column(name = "tno", nullable = false, columnDefinition = "VARCHAR(10)")
    private String tno;

    @Column(name = "tname", nullable = false, length = 50)
    private String tname;

    // 性别通常只有1位，保留 CHAR(1) 是可以的，也可以改为 VARCHAR(1)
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Teacher teacher = (Teacher) o;

        // 1. 字符串字段：使用 trim() 避免 Oracle 空格问题
        boolean tnoEq = compareStrings(this.tno, teacher.tno);
        boolean tnameEq = compareStrings(this.tname, teacher.tname);
        boolean tsexEq = compareStrings(this.tsex, teacher.tsex);
        boolean ttitleEq = compareStrings(this.ttitle, teacher.ttitle);
        boolean tdeptEq = compareStrings(this.tdept, teacher.tdept);

        // 2. 整型字段：直接比较
        boolean tageEq = java.util.Objects.equals(this.tage, teacher.tage);

        // 3. 金额字段：使用 compareTo 忽略精度 (5000.00 == 5000)
        boolean salaryEq = compareBigDecimals(this.tsalary, teacher.tsalary);
        boolean allowanceEq = compareBigDecimals(this.tallowance, teacher.tallowance);

        return tnoEq && tnameEq && tsexEq && ttitleEq && tdeptEq && tageEq && salaryEq && allowanceEq;
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(tno, tname); // 简化 HashCode，只用关键字段即可
    }

    // --- 辅助方法 (请将这两个方法复制到 Teacher 类内部) ---
    private boolean compareStrings(String s1, String s2) {
        String str1 = (s1 == null) ? "" : s1.trim();
        String str2 = (s2 == null) ? "" : s2.trim();
        return str1.equals(str2);
    }

    private boolean compareBigDecimals(BigDecimal b1, BigDecimal b2) {
        if (b1 == null && b2 == null) return true;
        if (b1 == null || b2 == null) return false;
        return b1.compareTo(b2) == 0;
    }
}