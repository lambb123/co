package com.example.db_sync_system;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;

@SpringBootApplication(exclude = {
        DataSourceAutoConfiguration.class
})
public class DbSyncSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(DbSyncSystemApplication.class, args);
    }
}