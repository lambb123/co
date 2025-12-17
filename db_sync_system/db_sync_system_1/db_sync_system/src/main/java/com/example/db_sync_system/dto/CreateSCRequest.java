package com.example.db_sync_system.dto;

import com.example.db_sync_system.entity.SC;

public class CreateSCRequest {
    private SC sc;
    private String sourceDb;

    // 默认构造方法
    public CreateSCRequest() {}

    // 带参数构造方法
    public CreateSCRequest(SC sc, String sourceDb) {
        this.sc = sc;
        this.sourceDb = sourceDb;
    }

    // Getter 和 Setter 方法
    public SC getSC() {
        return sc;
    }

    public void setSC(SC sc) {
        this.sc = sc;
    }

    public String getSourceDb() {
        return sourceDb;
    }

    public void setSourceDb(String sourceDb) {
        this.sourceDb = sourceDb;
    }
}