package com.example.bank.config;

import com.example.bank.sharding.ShardRoutingDataSource;
import com.zaxxer.hikari.HikariDataSource;
import java.util.HashMap;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@EnableConfigurationProperties(BankDataSourceProperties.class)
public class DataSourceConfig {

    @Bean
    public DataSource lookupDataSource(BankDataSourceProperties properties) {
        return createHikari("lookup", properties.getLookup());
    }

    @Bean
    @Primary
    public DataSource dataSource(BankDataSourceProperties properties) {
        Map<Object, Object> targets = new HashMap<>();
        properties.getShards().forEach((key, cfg) -> targets.put(key, createHikari(key, cfg)));

        ShardRoutingDataSource routingDataSource = new ShardRoutingDataSource();
        routingDataSource.setTargetDataSources(targets);
        routingDataSource.setDefaultTargetDataSource(targets.values().iterator().next());
        routingDataSource.afterPropertiesSet();
        return routingDataSource;
    }

    @Bean
    public JdbcTemplate lookupJdbcTemplate(@Qualifier("lookupDataSource") DataSource lookupDataSource) {
        return new JdbcTemplate(lookupDataSource);
    }

    private HikariDataSource createHikari(String poolName, BankDataSourceProperties.DbConfig cfg) {
        HikariDataSource ds = new HikariDataSource();
        ds.setPoolName("bank-" + poolName);
        ds.setJdbcUrl(cfg.getJdbcUrl());
        ds.setUsername(cfg.getUsername());
        ds.setPassword(cfg.getPassword());
        ds.setDriverClassName("org.postgresql.Driver");
        ds.setMaximumPoolSize(cfg.getPoolSize());
        ds.setMinimumIdle(1);
        ds.setConnectionTimeout(30_000);
        ds.setIdleTimeout(600_000);
        ds.setMaxLifetime(1_800_000);
        // Helpful when PgBouncer uses transaction pooling.
        ds.addDataSourceProperty("prepareThreshold", "0");
        return ds;
    }
}
