package com.grovemind.api.dto;

import java.util.List;

public record TeamDto(
        long id,
        String name,
        String realm,
        String region,
        List<HealerDto> healers
) {}
