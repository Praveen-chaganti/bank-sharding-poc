package com.example.bank.dto;

import jakarta.validation.constraints.NotBlank;

public record MoveRegionRequest(@NotBlank String newRegion, boolean migrateShard) {}
