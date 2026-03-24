package com.grovemind.integration.blizzard.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * DTO for the Blizzard Character Profile API response.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BlizzardCharacterResponse(
        long id,
        String name,
        String realm,
        int level,
        @JsonProperty("character_class") CharacterClass characterClass,
        @JsonProperty("active_spec") ActiveSpec activeSpec,
        @JsonProperty("equipped_item_level") int equippedItemLevel,
        // TODO: Populate from the separate /profile/wow/character/{realm}/{name}/specializations endpoint.
        //       The base character profile does not include talent details; default to empty list for now.
        @JsonProperty("active_talents") List<String> activeTalents
) {

    /**
     * Compact constructor: default activeTalents to empty list when absent from JSON.
     */
    public BlizzardCharacterResponse {
        if (activeTalents == null) {
            activeTalents = List.of();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CharacterClass(
            String name,
            long id
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ActiveSpec(
            String name,
            long id
    ) {}
}
