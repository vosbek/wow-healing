package com.grovemind.integration.wcl.dto;

/**
 * DTO for a WCL healing event from the GraphQL events table.
 */
public record WclHealingEventResponse(
        long timestamp,
        int sourceID,
        String sourceName,
        int targetID,
        String targetName,
        int abilityGameID,
        String abilityName,
        int amount,
        int overheal,
        String type
) {
}
