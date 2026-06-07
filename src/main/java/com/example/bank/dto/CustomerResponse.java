package com.example.bank.dto;

import java.math.BigDecimal;

public record CustomerResponse(
        Long customerId,
        String fullName,
        String email,
        String profileRegion,
        String servedFromShard,
        BigDecimal balance
) {}
