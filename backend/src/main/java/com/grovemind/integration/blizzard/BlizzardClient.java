package com.grovemind.integration.blizzard;

import com.grovemind.domain.model.Healer;
import com.grovemind.integration.blizzard.dto.BlizzardCharacterResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;

/**
 * Client for the Blizzard WoW Character Profile API.
 * Fetches character data (class, spec, item level) and updates Healer entities.
 */
@Service
public class BlizzardClient {

    private static final Logger log = LoggerFactory.getLogger(BlizzardClient.class);

    private final WebClient webClient;
    private final BlizzardAuthService authService;
    private final String baseUrlTemplate;

    public BlizzardClient(
            BlizzardAuthService authService,
            @Value("${blizzard.api-url-template:https://{region}.api.blizzard.com}") String baseUrlTemplate,
            WebClient.Builder webClientBuilder) {
        this.authService = authService;
        this.baseUrlTemplate = baseUrlTemplate;
        this.webClient = webClientBuilder.build();
    }

    /**
     * Fetch a character profile from the Blizzard API.
     *
     * @param name   character name (lowercase)
     * @param realm  realm slug (e.g. "area-52")
     * @param region region code (e.g. "us", "eu")
     * @return character profile response
     */
    public BlizzardCharacterResponse fetchCharacter(String name, String realm, String region) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be null or blank");
        }
        if (realm == null || realm.isBlank()) {
            throw new IllegalArgumentException("realm must not be null or blank");
        }
        if (region == null || region.isBlank()) {
            throw new IllegalArgumentException("region must not be null or blank");
        }

        String baseUrl = baseUrlTemplate.replace("{region}", region.toLowerCase());

        String uri = UriComponentsBuilder.fromHttpUrl(baseUrl)
                .pathSegment("profile", "wow", "character",
                        realm.toLowerCase(), name.toLowerCase())
                .queryParam("namespace", "profile-" + region.toLowerCase())
                .queryParam("locale", "en_US")
                .build()
                .toUriString();

        log.info("Fetching Blizzard character profile: {}-{} ({})", name, realm, region);

        String token = authService.getAccessToken();

        return webClient.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .bodyToMono(BlizzardCharacterResponse.class)
                .block();
    }

    /**
     * Fetch character data from Blizzard and update the healer entity fields.
     *
     * @param healer the healer entity to refresh
     */
    public void refreshHealer(Healer healer) {
        if (healer.getRealm() == null || healer.getRegion() == null) {
            log.warn("Cannot refresh healer {} — missing realm or region", healer.getCharacterName());
            return;
        }

        BlizzardCharacterResponse response = fetchCharacter(
                healer.getCharacterName(),
                healer.getRealm(),
                healer.getRegion());

        if (response != null) {
            healer.setBlizzardCharacterId(response.id());
            healer.setItemLevel(response.equippedItemLevel());
            if (response.characterClass() != null) {
                healer.setClassName(response.characterClass().name());
            }
            if (response.activeSpec() != null) {
                healer.setSpecName(response.activeSpec().name());
            }
            healer.setUpdatedAt(LocalDateTime.now());
            log.info("Refreshed healer {} from Blizzard: ilvl={}, class={}, spec={}",
                    healer.getCharacterName(), response.equippedItemLevel(),
                    response.characterClass() != null ? response.characterClass().name() : "unknown",
                    response.activeSpec() != null ? response.activeSpec().name() : "unknown");
        }
    }
}
