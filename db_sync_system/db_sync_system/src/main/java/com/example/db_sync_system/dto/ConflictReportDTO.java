package com.example.db_sync_system.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * 冲突汇总报告 DTO (升级版)
 * 新增 dbData 字段，携带各数据库的详细数据
 */
public class ConflictReportDTO {
    private String tableName;

    // 拆分主键，适配 ResolveConflictRequest
    private String id1; // 主键1 (Sno, Tno, Cno)
    private String id2; // 主键2 (SC/TC 表的 Cno，其他表为 null)

    private List<String> conflictDbs;

    // 【新增】存储各数据库的详细数据
    // Key: dbName (mysql, oracle, sqlserver)
    // Value: 实体对象 (Student, Teacher, etc.)
    private Map<String, Object> dbData;

    public ConflictReportDTO() {
        this.conflictDbs = new ArrayList<>();
        this.dbData = new HashMap<>();
    }

    // 全参构造 (升级)
    public ConflictReportDTO(String tableName, String id1, String id2, List<String> conflictDbs, Map<String, Object> dbData) {
        this.tableName = tableName;
        this.id1 = id1;
        this.id2 = id2;
        this.conflictDbs = conflictDbs;
        this.dbData = dbData;
    }

    // Getters & Setters
    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getId1() { return id1; }
    public void setId1(String id1) { this.id1 = id1; }

    public String getId2() { return id2; }
    public void setId2(String id2) { this.id2 = id2; }

    public List<String> getConflictDbs() { return conflictDbs; }
    public void setConflictDbs(List<String> conflictDbs) { this.conflictDbs = conflictDbs; }

    public Map<String, Object> getDbData() { return dbData; }
    public void setDbData(Map<String, Object> dbData) { this.dbData = dbData; }
}