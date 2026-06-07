package com.example.bank.sharding;

public final class ShardContext {
    private static final ThreadLocal<String> CURRENT_SHARD = new ThreadLocal<>();
    private ShardContext() {}

    public static void setShard(String shardKey) { CURRENT_SHARD.set(shardKey); }
    public static String getShard() { return CURRENT_SHARD.get(); }
    public static void clear() { CURRENT_SHARD.remove(); }
}
