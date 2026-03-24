package com.grovemind.api.dto;

public record HealerDto(
        long id,
        String characterName,
        String className,
        String specName,
        int itemLevel
) {}
