package com.example.db_sync_system.dto;

import com.example.db_sync_system.entity.TC;


public class CreateTCRequest {
    private TC tc;
    private String sourceDb;

    // 默认构造方法
    public CreateTCRequest() {}

    // 带参数构造方法
    public CreateTCRequest(TC tc, String sourceDb) {
        this.tc  = tc;
        this.sourceDb = sourceDb;
    }

    // Getter 和 Setter 方法
    public TC getTC() {
        return tc;
    }

    public void setTC(TC tc) {
        this.tc = tc;
    }

    public String getSourceDb() {
        return sourceDb;
    }

    public void setSourceDb(String sourceDb) {
        this.sourceDb = sourceDb;
    }
}