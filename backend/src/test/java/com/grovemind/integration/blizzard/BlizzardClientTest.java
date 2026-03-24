package com.grovemind.integration.blizzard;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.grovemind.domain.model.Healer;
import com.grovemind.integration.blizzard.dto.BlizzardCharacterResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for BlizzardAuthService and BlizzardClient using WireMock.
 */
class BlizzardClientTest {

    private WireMockServer wireMockServer;
    private BlizzardAuthService authService;
    private BlizzardClient blizzardClient;

    @BeforeEach
    void setUp() {
        wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMockServer.start();
        WireMock.configureFor("localhost", wireMockServer.port());

        String baseUrl = "http://localhost:" + wireMockServer.port();

        // Set up auth service pointing to WireMock
        authService = new BlizzardAuthService(
                "test-bnet-id",
                "test-bnet-secret",
                baseUrl + "/oauth/token",
                WebClient.builder()
        );

        // Set up client with WireMock base URL (using {region} placeholder replaced by client)
        blizzardClient = new BlizzardClient(
                authService,
                baseUrl,
                WebClient.builder()
        );
    }

    @AfterEach
    void tearDown() {
        wireMockServer.stop();
    }

    // --- BlizzardAuthService tests ---

    @Test
    void getAccessToken_callsOAuthEndpoint_returnsToken() {
        wireMockServer.stubFor(post(urlEqualTo("/oauth/token"))
                .withRequestBody(containing("grant_type=client_credentials"))
                .withRequestBody(containing("client_id=test-bnet-id"))
                .withRequestBody(containing("client_secret=test-bnet-secret"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "access_token": "bnet-token-123",
                                    "token_type": "Bearer",
                                    "expires_in": 86400
                                }
                                """)));

        String token = authService.getAccessToken();

        assertThat(token).isEqualTo("bnet-token-123");
        wireMockServer.verify(1, postRequestedFor(urlEqualTo("/oauth/token")));
    }

    @Test
    void getAccessToken_cachesToken_doesNotCallAgain() {
        wireMockServer.stubFor(post(urlEqualTo("/oauth/token"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "access_token": "cached-bnet-token",
                                    "token_type": "Bearer",
                                    "expires_in": 86400
                                }
                                """)));

        String token1 = authService.getAccessToken();
        String token2 = authService.getAccessToken();

        assertThat(token1).isEqualTo("cached-bnet-token");
        assertThat(token2).isEqualTo("cached-bnet-token");
        wireMockServer.verify(1, postRequestedFor(urlEqualTo("/oauth/token")));
    }

    @Test
    void getAccessToken_afterInvalidate_fetchesNewToken() {
        wireMockServer.stubFor(post(urlEqualTo("/oauth/token"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "access_token": "refreshed-bnet-token",
                                    "token_type": "Bearer",
                                    "expires_in": 86400
                                }
                                """)));

        authService.getAccessToken();
        authService.invalidateToken();
        String token = authService.getAccessToken();

        assertThat(token).isEqualTo("refreshed-bnet-token");
        wireMockServer.verify(2, postRequestedFor(urlEqualTo("/oauth/token")));
    }

    @Test
    void getAccessToken_serverError_throwsException() {
        wireMockServer.stubFor(post(urlEqualTo("/oauth/token"))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Internal Server Error")));

        assertThatThrownBy(() -> authService.getAccessToken())
                .isInstanceOf(Exception.class);
    }

    // --- BlizzardClient tests ---

    @Test
    void fetchCharacter_returnsCorrectCharacterData() {
        // Stub the auth endpoint
        wireMockServer.stubFor(post(urlEqualTo("/oauth/token"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "access_token": "bnet-token",
                                    "token_type": "Bearer",
                                    "expires_in": 86400
                                }
                                """)));

        // Stub the character profile endpoint
        wireMockServer.stubFor(get(urlPathEqualTo("/profile/wow/character/area-52/treebeard"))
                .withQueryParam("namespace", equalTo("profile-us"))
                .withQueryParam("locale", equalTo("en_US"))
                .withHeader("Authorization", equalTo("Bearer bnet-token"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "id": 123456789,
                                    "name": "Treebeard",
                                    "realm": "Area 52",
                                    "level": 80,
                                    "character_class": {
                                        "name": "Druid",
                                        "id": 11
                                    },
                                    "active_spec": {
                                        "name": "Restoration",
                                        "id": 105
                                    },
                                    "equipped_item_level": 626,
                                    "active_title": {
                                        "name": "the Awakened"
                                    }
                                }
                                """)));

        BlizzardCharacterResponse response = blizzardClient.fetchCharacter("Treebeard", "area-52", "us");

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(123456789L);
        assertThat(response.name()).isEqualTo("Treebeard");
        assertThat(response.level()).isEqualTo(80);
        assertThat(response.characterClass().name()).isEqualTo("Druid");
        assertThat(response.activeSpec().name()).isEqualTo("Restoration");
        assertThat(response.equippedItemLevel()).isEqualTo(626);
    }

    @Test
    void refreshHealer_updatesHealerFields() {
        // Stub the auth endpoint
        wireMockServer.stubFor(post(urlEqualTo("/oauth/token"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "access_token": "bnet-token",
                                    "token_type": "Bearer",
                                    "expires_in": 86400
                                }
                                """)));

        // Stub the character profile endpoint
        wireMockServer.stubFor(get(urlPathEqualTo("/profile/wow/character/area-52/treebeard"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "id": 987654321,
                                    "name": "Treebeard",
                                    "realm": "Area 52",
                                    "level": 80,
                                    "character_class": {
                                        "name": "Druid",
                                        "id": 11
                                    },
                                    "active_spec": {
                                        "name": "Restoration",
                                        "id": 105
                                    },
                                    "equipped_item_level": 630
                                }
                                """)));

        Healer healer = new Healer();
        healer.setCharacterName("Treebeard");
        healer.setRealm("area-52");
        healer.setRegion("us");
        healer.setClassName("Unknown");
        healer.setSpecName("Unknown");
        healer.setCreatedAt(LocalDateTime.now());
        healer.setUpdatedAt(LocalDateTime.now());

        blizzardClient.refreshHealer(healer);

        assertThat(healer.getBlizzardCharacterId()).isEqualTo(987654321L);
        assertThat(healer.getItemLevel()).isEqualTo(630);
        assertThat(healer.getClassName()).isEqualTo("Druid");
        assertThat(healer.getSpecName()).isEqualTo("Restoration");
        assertThat(healer.getUpdatedAt()).isNotNull();
    }

    @Test
    void refreshHealer_missingRealm_skipsRefresh() {
        Healer healer = new Healer();
        healer.setCharacterName("Treebeard");
        healer.setRegion("us");
        // realm is null
        healer.setClassName("Unknown");
        healer.setSpecName("Unknown");
        healer.setCreatedAt(LocalDateTime.now());
        healer.setUpdatedAt(LocalDateTime.now());

        blizzardClient.refreshHealer(healer);

        // Should not have updated anything
        assertThat(healer.getClassName()).isEqualTo("Unknown");
        assertThat(healer.getItemLevel()).isNull();
    }
}
