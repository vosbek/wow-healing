package com.grovemind.integration.raiderio.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

/**
 * DTO for the Raider.io Character Profile API response.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RaiderIoProfileResponse(
        String name,
        String race,
        @JsonProperty("class") String characterClass,
        @JsonProperty("active_spec_name") String activeSpecName,
        @JsonProperty("active_spec_role") String activeSpecRole,
        String gender,
        String faction,
        @JsonProperty("achievement_points") int achievementPoints,
        @JsonProperty("profile_url") String profileUrl,
        @JsonProperty("raid_progression") Map<String, RaidProgression> raidProgression,
        @JsonProperty("mythic_plus_scores_by_season") List<MythicPlusSeasonScore> mythicPlusScoresBySeason,
        @JsonProperty("best_perf_avg") Double bestPerfAvg
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RaidProgression(
            String summary,
            @JsonProperty("total_bosses") int totalBosses,
            @JsonProperty("normal_bosses_killed") int normalBossesKilled,
            @JsonProperty("heroic_bosses_killed") int heroicBossesKilled,
            @JsonProperty("mythic_bosses_killed") int mythicBossesKilled
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MythicPlusSeasonScore(
            String season,
            MythicPlusScores scores
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MythicPlusScores(
            double all,
            double dps,
            double healer,
            double tank,
            double spec_0,
            double spec_1,
            double spec_2,
            double spec_3
    ) {}
}
