package com.grovemind.api.dto;

import java.util.List;

public record DecisionPointDto(
        long id,
        long timestampMs,
        double compositeScore,
        double raidHealthDelta,
        String description,
        List<HealerActionDto> healerActions,
        List<HealerActionDto> benchmarkActions,
        boolean overlapDetected,
        boolean gapDetected,
        boolean persistentAcrossPulls
) {}
