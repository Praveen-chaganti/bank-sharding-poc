package com.example.bank.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record CreateCustomerRequest(
        @NotNull Long customerId,
        @NotBlank String fullName,
        @Email @NotBlank String email,
        @NotBlank String region,
        @PositiveOrZero BigDecimal balance
) {}
