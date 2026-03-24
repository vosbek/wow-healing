package com.grovemind.api.dto;

import java.util.List;

public record OverlapItemDto(
        long timestampMs,
        String description,
        List<String> healersInvolved,
        List<String> cooldownsUsed,
        int wastedHealing,
        String pullTrend
) {}
