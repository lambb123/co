package com.example.db_sync_system.config;

import org.springframework.orm.jpa.persistenceunit.MutablePersistenceUnitInfo;
import org.springframework.orm.jpa.persistenceunit.PersistenceUnitPostProcessor;

public class ExcludeSyncLogPostProcessor implements PersistenceUnitPostProcessor {
    @Override
    public void postProcessPersistenceUnitInfo(MutablePersistenceUnitInfo pui) {
        // 排除SyncLog实体（请替换为实际的全类名）
        pui.getManagedClassNames().remove("com.example.db_sync_system.entity.SyncLog");
        pui.getManagedClassNames().remove("com.example.db_sync_system.entity.new_SyncLog");
    }
}