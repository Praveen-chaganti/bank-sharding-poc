package com.example.bank.sharding;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ShardLookupRepository {
    private final JdbcTemplate jdbcTemplate;

    public ShardLookupRepository(JdbcTemplate lookupJdbcTemplate) {
        this.jdbcTemplate = lookupJdbcTemplate;
    }

    public Optional<ShardInfo> findByCustomerId(Long customerId) {
        return jdbcTemplate.query("""
                select customer_id, region, shard_id, shard_key, status
                from customer_shard_lookup
                where customer_id = ?
                """, this::map, customerId).stream().findFirst();
    }

    public Optional<Long> findCustomerIdByEmail(String email) {
        return jdbcTemplate.query("select customer_id from customer_email_lookup where email = ?",
                (rs, rowNum) -> rs.getLong("customer_id"), email).stream().findFirst();
    }

    public void upsert(Long customerId, String email, String region, int shardId, String shardKey, String status) {
        jdbcTemplate.update("""
                insert into customer_shard_lookup(customer_id, region, shard_id, shard_key, status)
                values (?, ?, ?, ?, ?)
                on conflict(customer_id) do update set
                  region = excluded.region,
                  shard_id = excluded.shard_id,
                  shard_key = excluded.shard_key,
                  status = excluded.status
                """, customerId, region, shardId, shardKey, status);

        jdbcTemplate.update("""
                insert into customer_email_lookup(email, customer_id)
                values (?, ?)
                on conflict(email) do update set customer_id = excluded.customer_id
                """, email, customerId);
    }

    private ShardInfo map(ResultSet rs, int rowNum) throws SQLException {
        return new ShardInfo(
                rs.getLong("customer_id"),
                rs.getString("region"),
                rs.getInt("shard_id"),
                rs.getString("shard_key"),
                rs.getString("status")
        );
    }
}
