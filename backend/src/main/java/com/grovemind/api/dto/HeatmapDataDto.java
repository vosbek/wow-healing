package com.grovemind.api.dto;

import java.util.List;

public record HeatmapDataDto(
        long fightId,
        long durationMs,
        List<HeatmapLaneDto> lanes,
        List<BossEventDto> bossEvents,
        List<PhaseMarkerDto> phaseMarkers,
        List<HeatmapLaneDto> benchmarkBaseline
) {}
