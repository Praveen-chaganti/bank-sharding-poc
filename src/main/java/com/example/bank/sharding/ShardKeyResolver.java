package com.example.bank.sharding;

import org.springframework.stereotype.Component;

@Component
public class ShardKeyResolver {
    private static final int SHARDS_PER_REGION = 2;

    public String resolveShardKey(String region, Long customerId) {
        int shardId = Math.floorMod(customerId.hashCode(), SHARDS_PER_REGION);
        return normalizeRegion(region) + "_SHARD_" + shardId;
    }

    public int resolveShardId(Long customerId) {
        return Math.floorMod(customerId.hashCode(), SHARDS_PER_REGION);
    }

    public String normalizeRegion(String region) {
        return region.trim().toUpperCase().replace('-', '_');
    }
}
