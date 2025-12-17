package com.example.db_sync_system.dto;

public class ResolveConflictRequest {
    // 冲突记录的主键
    // 如果是单主键表(Student/Teacher/Course)，只用 id1
    // 如果是复合主键表(SC/TC)，用 id1 和 id2
    private String id1;
    private String id2;

    // 用户选择的“正确”数据库 (Winner)，如 "oracle"
    private String chosenDb;

    // Getters & Setters
    public String getId1() { return id1; }
    public void setId1(String id1) { this.id1 = id1; }

    public String getId2() { return id2; }
    public void setId2(String id2) { this.id2 = id2; }

    public String getChosenDb() { return chosenDb; }
    public void setChosenDb(String chosenDb) { this.chosenDb = chosenDb; }
}