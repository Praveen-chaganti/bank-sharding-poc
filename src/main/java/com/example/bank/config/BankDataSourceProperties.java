package com.example.bank.config;

import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "bank.datasource")
public class BankDataSourceProperties {
    private DbConfig lookup;
    private Map<String, DbConfig> shards;

    @Getter
    @Setter
    public static class DbConfig {
        private String jdbcUrl;
        private String username;
        private String password;
        private int poolSize = 5;
    }
}
