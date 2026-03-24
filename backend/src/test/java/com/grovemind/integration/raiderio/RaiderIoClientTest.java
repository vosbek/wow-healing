package com.grovemind.integration.raiderio;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.grovemind.domain.model.Healer;
import com.grovemind.integration.raiderio.dto.RaiderIoProfileResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for RaiderIoClient using WireMock.
 */
class RaiderIoClientTest {

    private WireMockServer wireMockServer;
    private RaiderIoClient raiderIoClient;

    @BeforeEach
    void setUp() {
        wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMockServer.start();
        WireMock.configureFor("localhost", wireMockServer.port());

        String baseUrl = "http://localhost:" + wireMockServer.port();

        raiderIoClient = new RaiderIoClient(
                baseUrl,
                WebClient.builder()
        );
    }

    @AfterEach
    void tearDown() {
        wireMockServer.stop();
    }

    @Test
    void fetchProfile_returnsCorrectProfileData() {
        wireMockServer.stubFor(get(urlPathEqualTo("/api/v1/characters/profile"))
                .withQueryParam("region", equalTo("us"))
                .withQueryParam("realm", equalTo("area-52"))
                .withQueryParam("name", equalTo("treebeard"))
                .withQueryParam("fields", equalTo("raid_progression,mythic_plus_scores_by_season:current"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "name": "Treebeard",
                                    "race": "Night Elf",
                                    "class": "Druid",
                                    "active_spec_name": "Restoration",
                                    "active_spec_role": "HEALING",
                                    "gender": "female",
                                    "faction": "alliance",
                                    "achievement_points": 25000,
                                    "profile_url": "https://raider.io/characters/us/area-52/Treebeard",
                                    "raid_progression": {
                                        "nerubar-palace": {
                                            "summary": "8/8 M",
                                            "total_bosses": 8,
                                            "normal_bosses_killed": 8,
                                            "heroic_bosses_killed": 8,
                                            "mythic_bosses_killed": 8
                                        }
                                    },
                                    "mythic_plus_scores_by_season": [
                                        {
                                            "season": "season-tww-1",
                                            "scores": {
                                                "all": 2850.5,
                                                "dps": 0,
                                                "healer": 2850.5,
                                                "tank": 0,
                                                "spec_0": 0,
                                                "spec_1": 0,
                                                "spec_2": 0,
                                                "spec_3": 2850.5
                                            }
                                        }
                                    ]
                                }
                                """)));

        RaiderIoProfileResponse response = raiderIoClient.fetchProfile("Treebeard", "area-52", "us");

        assertThat(response).isNotNull();
        assertThat(response.name()).isEqualTo("Treebeard");
        assertThat(response.characterClass()).isEqualTo("Druid");
        assertThat(response.activeSpecName()).isEqualTo("Restoration");
        assertThat(response.activeSpecRole()).isEqualTo("HEALING");
        assertThat(response.profileUrl()).isEqualTo("https://raider.io/characters/us/area-52/Treebeard");

        // Verify raid progression
        assertThat(response.raidProgression()).containsKey("nerubar-palace");
        RaiderIoProfileResponse.RaidProgression progression = response.raidProgression().get("nerubar-palace");
        assertThat(progression.summary()).isEqualTo("8/8 M");
        assertThat(progression.mythicBossesKilled()).isEqualTo(8);

        // Verify M+ scores
        assertThat(response.mythicPlusScoresBySeason()).hasSize(1);
        assertThat(response.mythicPlusScoresBySeason().get(0).season()).isEqualTo("season-tww-1");
        assertThat(response.mythicPlusScoresBySeason().get(0).scores().healer()).isEqualTo(2850.5);
    }

    @Test
    void fetchProfile_retriesOn429() {
        // First call returns 429, second returns success
        wireMockServer.stubFor(get(urlPathEqualTo("/api/v1/characters/profile"))
                .inScenario("rateLimited")
                .whenScenarioStateIs("Started")
                .willReturn(aResponse()
                        .withStatus(429)
                        .withBody("Too Many Requests"))
                .willSetStateTo("retried"));

        wireMockServer.stubFor(get(urlPathEqualTo("/api/v1/characters/profile"))
                .inScenario("rateLimited")
                .whenScenarioStateIs("retried")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "name": "Treebeard",
                                    "race": "Night Elf",
                                    "class": "Druid",
                                    "active_spec_name": "Restoration",
                                    "active_spec_role": "HEALING",
                                    "gender": "female",
                                    "faction": "alliance",
                                    "achievement_points": 25000,
                                    "profile_url": "https://raider.io/characters/us/area-52/Treebeard",
                                    "raid_progression": {},
                                    "mythic_plus_scores_by_season": []
                                }
                                """)));

        RaiderIoProfileResponse response = raiderIoClient.fetchProfile("Treebeard", "area-52", "us");

        assertThat(response).isNotNull();
        assertThat(response.name()).isEqualTo("Treebeard");
        // Verify two requests were made
        wireMockServer.verify(2, getRequestedFor(urlPathEqualTo("/api/v1/characters/profile")));
    }

    @Test
    void refreshHealer_updatesProfileUrl() {
        wireMockServer.stubFor(get(urlPathEqualTo("/api/v1/characters/profile"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "name": "Treebeard",
                                    "race": "Night Elf",
                                    "class": "Druid",
                                    "active_spec_name": "Restoration",
                                    "active_spec_role": "HEALING",
                                    "gender": "female",
                                    "faction": "alliance",
                                    "achievement_points": 25000,
                                    "profile_url": "https://raider.io/characters/us/area-52/Treebeard",
                                    "raid_progression": {},
                                    "mythic_plus_scores_by_season": []
                                }
                                """)));

        Healer healer = new Healer();
        healer.setCharacterName("Treebeard");
        healer.setRealm("area-52");
        healer.setRegion("us");
        healer.setClassName("Druid");
        healer.setSpecName("Restoration");
        healer.setCreatedAt(LocalDateTime.now());
        healer.setUpdatedAt(LocalDateTime.now());

        raiderIoClient.refreshHealer(healer);

        assertThat(healer.getRaiderioProfileUrl())
                .isEqualTo("https://raider.io/characters/us/area-52/Treebeard");
    }

    @Test
    void refreshHealer_missingRealm_skipsRefresh() {
        Healer healer = new Healer();
        healer.setCharacterName("Treebeard");
        healer.setRegion("us");
        // realm is null
        healer.setClassName("Druid");
        healer.setSpecName("Restoration");
        healer.setCreatedAt(LocalDateTime.now());
        healer.setUpdatedAt(LocalDateTime.now());

        raiderIoClient.refreshHealer(healer);

        assertThat(healer.getRaiderioProfileUrl()).isNull();
    }
}
