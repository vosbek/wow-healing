package com.grovemind.api.dto;

public record ImportRequestDto(
        String reportCode,
        long teamId
) {}
