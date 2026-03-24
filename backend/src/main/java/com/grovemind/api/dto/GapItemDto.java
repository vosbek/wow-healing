package com.grovemind.api.dto;

public record GapItemDto(
        long timestampMs,
        String targetPlayer,
        String severity,
        boolean resultedInDeath,
        String description,
        String pullTrend
) {}
