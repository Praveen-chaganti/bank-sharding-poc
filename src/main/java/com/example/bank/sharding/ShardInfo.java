package com.example.bank.sharding;

public record ShardInfo(Long customerId, String region, Integer shardId, String shardKey, String status) {}
