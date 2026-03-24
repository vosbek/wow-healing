package com.grovemind.api.dto;

import java.util.List;

public record GapOverlapReportDto(
        long fightId,
        List<OverlapItemDto> overlaps,
        List<GapItemDto> gaps,
        List<HealerOpportunitiesDto> healerOpportunities
) {}
