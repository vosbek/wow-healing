package com.grovemind.api.dto;

public record HealerActionDto(
        String healerName,
        String specName,
        String action,
        String spellName
) {}
