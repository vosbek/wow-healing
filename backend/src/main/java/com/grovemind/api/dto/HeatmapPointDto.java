package com.grovemind.api.dto;

public record HeatmapPointDto(
        long timestampMs,
        double healingPressure,
        boolean isOverlap,
        boolean isGap
) {}
