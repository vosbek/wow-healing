package com.grovemind.integration.blizzard;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Instant;

/**
 * Handles OAuth2 client credentials flow for Blizzard API authentication.
 * Caches the access token in memory and refreshes when expired.
 */
@Service
public class BlizzardAuthService {

    private static final Logger log = LoggerFactory.getLogger(BlizzardAuthService.class);

    private final WebClient authWebClient;
    private final String clientId;
    private final String clientSecret;
    private final String tokenUrl;

    private String cachedToken;
    private Instant tokenExpiry;

    public BlizzardAuthService(
            @Value("${blizzard.client-id}") String clientId,
            @Value("${blizzard.client-secret}") String clientSecret,
            @Value("${blizzard.token-url:https://oauth.battle.net/token}") String tokenUrl,
            WebClient.Builder webClientBuilder) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.tokenUrl = tokenUrl;
        this.authWebClient = webClientBuilder.build();
    }

    /**
     * Returns a valid access token, fetching a new one if the cached token
     * is null or expired.
     */
    public synchronized String getAccessToken() {
        if (cachedToken != null && tokenExpiry != null && Instant.now().isBefore(tokenExpiry)) {
            return cachedToken;
        }
        return refreshToken();
    }

    private String refreshToken() {
        log.info("Fetching new Blizzard access token");

        TokenResponse response = authWebClient.post()
                .uri(tokenUrl)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(BodyInserters.fromFormData("grant_type", "client_credentials")
                        .with("client_id", clientId)
                        .with("client_secret", clientSecret))
                .retrieve()
                .bodyToMono(TokenResponse.class)
                .block();

        if (response == null || response.accessToken() == null) {
            throw new IllegalStateException("Failed to obtain Blizzard access token");
        }

        this.cachedToken = response.accessToken();
        // Expire 60 seconds early to avoid edge cases, but never go negative
        this.tokenExpiry = Instant.now().plusSeconds(Math.max(response.expiresIn() - 60, 0));

        log.info("Obtained Blizzard access token, expires in {}s", response.expiresIn());
        return cachedToken;
    }

    /**
     * Clears the cached token, forcing a refresh on the next call.
     */
    public synchronized void invalidateToken() {
        this.cachedToken = null;
        this.tokenExpiry = null;
    }

    record TokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("token_type") String tokenType,
            @JsonProperty("expires_in") long expiresIn
    ) {
    }
}
