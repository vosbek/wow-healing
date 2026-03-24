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
        @JsonProperty("active_title") ActiveTitle activeTitle
) {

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

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ActiveTitle(
            String name
    ) {}
}
