package com.grovemind.api.dto;

public record BossEventDto(
        long timestampMs,
        String description,
        long damageAmount
) {}
