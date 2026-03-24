package com.grovemind.integration.wcl;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for WclAuthService using WireMock to mock the OAuth endpoint.
 */
class WclAuthServiceTest {

    private WireMockServer wireMockServer;
    private WclAuthService authService;

    @BeforeEach
    void setUp() {
        wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMockServer.start();
        WireMock.configureFor("localhost", wireMockServer.port());

        String tokenUrl = "http://localhost:" + wireMockServer.port() + "/oauth/token";
        authService = new WclAuthService(
                "test-client-id",
                "test-client-secret",
                tokenUrl,
                WebClient.builder()
        );
    }

    @AfterEach
    void tearDown() {
        wireMockServer.stop();
    }

    @Test
    void getAccessToken_callsOAuthEndpoint_returnsToken() {
        wireMockServer.stubFor(post(urlEqualTo("/oauth/token"))
                .withRequestBody(containing("grant_type=client_credentials"))
                .withRequestBody(containing("client_id=test-client-id"))
                .withRequestBody(containing("client_secret=test-client-secret"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "access_token": "test-token-123",
                                    "token_type": "Bearer",
                                    "expires_in": 86400
                                }
                                """)));

        String token = authService.getAccessToken();

        assertThat(token).isEqualTo("test-token-123");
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
                                    "access_token": "cached-token",
                                    "token_type": "Bearer",
                                    "expires_in": 86400
                                }
                                """)));

        // First call
        String token1 = authService.getAccessToken();
        // Second call should use cache
        String token2 = authService.getAccessToken();

        assertThat(token1).isEqualTo("cached-token");
        assertThat(token2).isEqualTo("cached-token");
        // Only one HTTP call should have been made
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
                                    "access_token": "new-token",
                                    "token_type": "Bearer",
                                    "expires_in": 86400
                                }
                                """)));

        authService.getAccessToken();
        authService.invalidateToken();
        String token = authService.getAccessToken();

        assertThat(token).isEqualTo("new-token");
        // Should have been called twice (initial + after invalidation)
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
}
