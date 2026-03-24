package com.grovemind.api.dto;

import java.util.List;

public record HealerOpportunitiesDto(
        String healerName,
        String specName,
        List<String> positives,
        List<String> opportunities
) {}
