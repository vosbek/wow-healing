package com.grovemind.integration.raiderio;

import com.grovemind.domain.model.Healer;
import com.grovemind.integration.raiderio.dto.RaiderIoProfileResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;

/**
 * Client for the Raider.io public REST API.
 * No authentication required. Implements backoff on 429 responses.
 */
@Service
public class RaiderIoClient {

    private static final Logger log = LoggerFactory.getLogger(RaiderIoClient.class);
    private static final int MAX_RETRIES = 3;
    private static final long INITIAL_BACKOFF_MS = 1000;

    private final WebClient webClient;
    private final String baseUrl;

    public RaiderIoClient(
            @Value("${raiderio.base-url:https://raider.io}") String baseUrl,
            WebClient.Builder webClientBuilder) {
        this.baseUrl = baseUrl;
        this.webClient = webClientBuilder.build();
    }

    /**
     * Fetch a character profile from Raider.io.
     *
     * @param name   character name
     * @param realm  realm slug (e.g. "area-52")
     * @param region region code (e.g. "us", "eu")
     * @return profile response with raid progression and M+ scores
     */
    public RaiderIoProfileResponse fetchProfile(String name, String realm, String region) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be null or blank");
        }
        if (realm == null || realm.isBlank()) {
            throw new IllegalArgumentException("realm must not be null or blank");
        }
        if (region == null || region.isBlank()) {
            throw new IllegalArgumentException("region must not be null or blank");
        }

        String url = UriComponentsBuilder.fromHttpUrl(baseUrl)
                .pathSegment("api", "v1", "characters", "profile")
                .queryParam("region", region.toLowerCase())
                .queryParam("realm", realm.toLowerCase())
                .queryParam("name", name.toLowerCase())
                .queryParam("fields", "raid_progression,mythic_plus_scores_by_season:current")
                .build()
                .toUriString();

        log.info("Fetching Raider.io profile: {}-{} ({})", name, realm, region);

        return executeWithBackoff(url);
    }

    /**
     * Fetch profile from Raider.io and update the healer entity.
     *
     * @param healer the healer entity to refresh
     */
    public void refreshHealer(Healer healer) {
        if (healer.getRealm() == null || healer.getRegion() == null) {
            log.warn("Cannot refresh healer {} from Raider.io — missing realm or region",
                    healer.getCharacterName());
            return;
        }

        try {
            RaiderIoProfileResponse response = fetchProfile(
                    healer.getCharacterName(),
                    healer.getRealm(),
                    healer.getRegion());

            if (response != null && response.profileUrl() != null) {
                healer.setRaiderioProfileUrl(response.profileUrl());
                healer.setUpdatedAt(LocalDateTime.now());
                log.info("Refreshed healer {} from Raider.io: profileUrl={}",
                        healer.getCharacterName(), response.profileUrl());
            }
        } catch (Exception e) {
            log.error("Failed to refresh healer {} from Raider.io", healer.getCharacterName(), e);
        }
    }

    private RaiderIoProfileResponse executeWithBackoff(String url) {
        int attempt = 0;
        long backoffMs = INITIAL_BACKOFF_MS;

        while (true) {
            try {
                return webClient.get()
                        .uri(url)
                        .retrieve()
                        .bodyToMono(RaiderIoProfileResponse.class)
                        .block();
            } catch (WebClientResponseException e) {
                if (e.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS && attempt < MAX_RETRIES) {
                    attempt++;
                    log.warn("Raider.io 429 rate limited, retrying in {}ms (attempt {}/{})",
                            backoffMs, attempt, MAX_RETRIES);
                    try {
                        Thread.sleep(backoffMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Interrupted during backoff", ie);
                    }
                    backoffMs *= 2;
                } else {
                    throw e;
                }
            }
        }
    }
}
