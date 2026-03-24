package com.grovemind.api.dto;

import java.util.List;

public record HeatmapLaneDto(
        long healerId,
        String healerName,
        String specName,
        List<HeatmapPointDto> dataPoints
) {}
