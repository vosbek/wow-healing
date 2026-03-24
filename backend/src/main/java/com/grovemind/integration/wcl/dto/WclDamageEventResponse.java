package com.grovemind.integration.wcl.dto;

/**
 * DTO for a WCL damage event from the GraphQL events table.
 * Used to track boss damage and player HP for the analysis engine.
 */
public record WclDamageEventResponse(
        long timestamp,
        int sourceID,
        String sourceName,
        boolean sourceIsFriendly,
        int targetID,
        String targetName,
        int abilityGameID,
        String abilityName,
        int amount,
        int overkill,
        int hitPoints,
        int maxHitPoints
) {
}
