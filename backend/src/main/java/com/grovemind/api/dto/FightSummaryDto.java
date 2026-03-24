package com.grovemind.api.dto;

public record FightSummaryDto(
        long id,
        String bossName,
        String difficulty,
        long durationMs,
        boolean isKill,
        String startTime,
        String raidNightDate,
        String importStatus,
        int pullNumber
) {}
