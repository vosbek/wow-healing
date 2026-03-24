package com.grovemind.integration.wcl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.grovemind.domain.model.*;
import com.grovemind.domain.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test for WclClient using WireMock for the GraphQL API
 * and the local PostgreSQL test database for persistence.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class WclClientTest {

    @Autowired
    private FightRepository fightRepository;

    @Autowired
    private HealingEventRepository healingEventRepository;

    @Autowired
    private CooldownUsageRepository cooldownUsageRepository;

    @Autowired
    private DamageEventRepository damageEventRepository;

    @Autowired
    private HealerRepository healerRepository;

    @Autowired
    private TeamRepository teamRepository;

    private WireMockServer wireMockServer;
    private WclClient wclClient;
    private Team testTeam;

    @BeforeEach
    void setUp() {
        wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMockServer.start();
        WireMock.configureFor("localhost", wireMockServer.port());

        // Create a WebClient pointing to WireMock
        String baseUrl = "http://localhost:" + wireMockServer.port();
        WebClient wclWebClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();

        ObjectMapper objectMapper = new ObjectMapper();
        WclFightParser fightParser = new WclFightParser();

        wclClient = new WclClient(
                wclWebClient,
                objectMapper,
                fightParser,
                fightRepository,
                healingEventRepository,
                cooldownUsageRepository,
                damageEventRepository,
                healerRepository,
                teamRepository
        );

        // Create a test team
        testTeam = new Team();
        testTeam.setName("Test Raid Team");
        testTeam.setRealm("Area-52");
        testTeam.setRegion("US");
        testTeam.setCreatedAt(LocalDateTime.now());
        testTeam.setUpdatedAt(LocalDateTime.now());
        testTeam = teamRepository.save(testTeam);
    }

    @AfterEach
    void tearDown() {
        wireMockServer.stop();
    }

    @Test
    void importReport_parsesReportMetadata() throws IOException {
        String reportJson = loadResource("/wcl/report-response-sample.json");

        wireMockServer.stubFor(post(urlEqualTo("/"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(reportJson)));

        var report = wclClient.importReport("testcode123");

        assertThat(report.title()).isEqualTo("Mythic Nerub-ar Palace - Night 3");
        assertThat(report.fights()).hasSize(2);
        assertThat(report.fights().get(0).name()).isEqualTo("Queen Ansurek");
        assertThat(report.fights().get(0).kill()).isTrue();
        assertThat(report.fights().get(1).name()).isEqualTo("Broodtwister Ovi'nax");
        assertThat(report.fights().get(1).kill()).isFalse();
    }

    @Test
    void importFight_savesAllEntities() throws IOException {
        String reportJson = loadResource("/wcl/report-response-sample.json");
        String healingJson = loadResource("/wcl/graphql-healing-response.json");
        String damageJson = loadResource("/wcl/graphql-damage-response.json");

        // First call: importReport (report metadata)
        // Second call: fetchHealingEvents
        // Third call: fetchDamageEvents
        wireMockServer.stubFor(post(urlEqualTo("/"))
                .inScenario("importFight")
                .whenScenarioStateIs("Started")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(reportJson))
                .willSetStateTo("reportFetched"));

        wireMockServer.stubFor(post(urlEqualTo("/"))
                .inScenario("importFight")
                .whenScenarioStateIs("reportFetched")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(healingJson))
                .willSetStateTo("healingFetched"));

        wireMockServer.stubFor(post(urlEqualTo("/"))
                .inScenario("importFight")
                .whenScenarioStateIs("healingFetched")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(damageJson)));

        Fight result = wclClient.importFight("testcode123", 1, testTeam.getId());

        // Verify fight was saved
        assertThat(result.getId()).isNotNull();
        assertThat(result.getBossName()).isEqualTo("Queen Ansurek");
        assertThat(result.getDifficulty()).isEqualTo("Mythic");
        assertThat(result.getIsKill()).isTrue();
        assertThat(result.getImportStatus()).isEqualTo(ImportStatus.COMPLETE);

        // Verify healing events were saved
        List<HealingEvent> healingEvents = healingEventRepository.findByFightIdOrderByTimestampMs(result.getId());
        assertThat(healingEvents).hasSize(2);

        // First healing event: Regrowth (direct heal)
        HealingEvent regrowth = healingEvents.stream()
                .filter(e -> e.getSpellName().equals("Regrowth"))
                .findFirst()
                .orElseThrow();
        assertThat(regrowth.getEventType()).isEqualTo(EventType.direct_heal);
        assertThat(regrowth.getIsCooldown()).isFalse();

        // Second healing event: Tranquility (cooldown)
        HealingEvent tranq = healingEvents.stream()
                .filter(e -> e.getSpellName().equals("Tranquility"))
                .findFirst()
                .orElseThrow();
        assertThat(tranq.getEventType()).isEqualTo(EventType.direct_heal);
        assertThat(tranq.getIsCooldown()).isTrue();

        // Verify cooldown usages were saved
        List<CooldownUsage> cooldowns = cooldownUsageRepository.findByFightIdOrderByTimestampMs(result.getId());
        assertThat(cooldowns).hasSize(1);
        assertThat(cooldowns.get(0).getSpellId()).isEqualTo(740);

        // Verify damage events were saved
        List<DamageEvent> damageEvents = damageEventRepository.findByFightIdOrderByTimestampMs(result.getId());
        assertThat(damageEvents).hasSize(1);
        assertThat(damageEvents.get(0).getSourceIsBoss()).isTrue();
        assertThat(damageEvents.get(0).getSourceName()).isEqualTo("Queen Ansurek");

        // Verify healers were created
        List<Healer> healers = healerRepository.findByTeamId(testTeam.getId());
        assertThat(healers).isNotEmpty();
        assertThat(healers.stream().map(Healer::getCharacterName))
                .contains("Treebeard");
    }

    @Test
    void importFight_onError_setsStatusToFailed() throws IOException {
        String reportJson = loadResource("/wcl/report-response-sample.json");

        // Report metadata succeeds
        wireMockServer.stubFor(post(urlEqualTo("/"))
                .inScenario("importFightFail")
                .whenScenarioStateIs("Started")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(reportJson))
                .willSetStateTo("reportFetched"));

        // Healing events call fails
        wireMockServer.stubFor(post(urlEqualTo("/"))
                .inScenario("importFightFail")
                .whenScenarioStateIs("reportFetched")
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Internal Server Error")));

        Fight result = wclClient.importFight("testcode123", 1, testTeam.getId());

        assertThat(result.getImportStatus()).isEqualTo(ImportStatus.FAILED);
    }

    @Test
    void searchBenchmarkKills_returnsMatchingBenchmarkFights() throws IOException {
        String rankingsJson = loadResource("/wcl/benchmark-rankings-response.json");

        wireMockServer.stubFor(post(urlEqualTo("/"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(rankingsJson)));

        BenchmarkCriteria criteria = new BenchmarkCriteria();
        criteria.setTeam(testTeam);
        criteria.setBossName("Queen Ansurek");
        criteria.setDifficulty("Mythic");
        criteria.setRaidSize(20);
        criteria.setHealerClasses(List.of("Druid", "Priest"));
        criteria.setHealerCountMin(2);
        criteria.setHealerCountMax(5);
        criteria.setCreatedAt(LocalDateTime.now());

        List<BenchmarkFight> results = wclClient.searchBenchmarkKills(criteria);

        assertThat(results).isNotEmpty();
        assertThat(results).allSatisfy(bf -> {
            assertThat(bf.getBossName()).isEqualTo("Queen Ansurek");
            assertThat(bf.getWclReportCode()).isNotNull();
            assertThat(bf.getDurationMs()).isGreaterThan(0);
            assertThat(bf.getHealerComp()).isNotEmpty();
            assertThat(bf.getFetchedAt()).isNotNull();
        });

        // Verify the first result matches our fixture data
        BenchmarkFight first = results.stream()
                .filter(bf -> bf.getWclReportCode().equals("benchReport1"))
                .findFirst()
                .orElseThrow();
        assertThat(first.getWclFightId()).isEqualTo(5);
        assertThat(first.getDurationMs()).isEqualTo(360000L);
        assertThat(first.getHealerComp()).contains("Druid Restoration", "Priest Holy");
    }

    @Test
    void searchBenchmarkKills_filtersOutByKillTimeRange() throws IOException {
        String rankingsJson = loadResource("/wcl/benchmark-rankings-response.json");

        wireMockServer.stubFor(post(urlEqualTo("/"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(rankingsJson)));

        BenchmarkCriteria criteria = new BenchmarkCriteria();
        criteria.setTeam(testTeam);
        criteria.setBossName("Queen Ansurek");
        criteria.setDifficulty("Mythic");
        criteria.setRaidSize(20);
        criteria.setHealerClasses(List.of("Druid"));
        criteria.setHealerCountMin(1);
        criteria.setHealerCountMax(5);
        // Only allow kills between 300-400 seconds (300000-400000 ms)
        criteria.setKillTimeMinMs(300000L);
        criteria.setKillTimeMaxMs(400000L);
        criteria.setCreatedAt(LocalDateTime.now());

        List<BenchmarkFight> results = wclClient.searchBenchmarkKills(criteria);

        // benchReport1 duration=360000 should pass, benchReport2 duration=420000 should be filtered,
        // benchReport3 duration=600000 should be filtered
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getWclReportCode()).isEqualTo("benchReport1");
    }

    @Test
    void searchBenchmarkKills_filtersOutByIlvlRange() throws IOException {
        String rankingsJson = loadResource("/wcl/benchmark-rankings-response.json");

        wireMockServer.stubFor(post(urlEqualTo("/"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(rankingsJson)));

        BenchmarkCriteria criteria = new BenchmarkCriteria();
        criteria.setTeam(testTeam);
        criteria.setBossName("Queen Ansurek");
        criteria.setDifficulty("Mythic");
        criteria.setRaidSize(20);
        criteria.setHealerClasses(List.of("Druid"));
        criteria.setHealerCountMin(1);
        criteria.setHealerCountMax(5);
        // Only ilvl 625-628
        criteria.setIlvlMin(new BigDecimal("625.0"));
        criteria.setIlvlMax(new BigDecimal("628.0"));
        criteria.setCreatedAt(LocalDateTime.now());

        List<BenchmarkFight> results = wclClient.searchBenchmarkKills(criteria);

        // benchReport1 bracket=626.5 should pass, benchReport2 bracket=630.0 filtered out, benchReport3 bracket=615.0 filtered out
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getWclReportCode()).isEqualTo("benchReport1");
    }

    @Test
    void importFight_partialOnDamageFailure_setsStatusToPartial() throws IOException {
        String reportJson = loadResource("/wcl/report-response-sample.json");
        String healingJson = loadResource("/wcl/graphql-healing-response.json");

        // Report metadata succeeds (first call)
        wireMockServer.stubFor(post(urlEqualTo("/"))
                .inScenario("partialImport")
                .whenScenarioStateIs("Started")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(reportJson))
                .willSetStateTo("reportFetched"));

        // Healing events succeed (second call)
        wireMockServer.stubFor(post(urlEqualTo("/"))
                .inScenario("partialImport")
                .whenScenarioStateIs("reportFetched")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(healingJson))
                .willSetStateTo("healingFetched"));

        // Damage events fail (third call)
        wireMockServer.stubFor(post(urlEqualTo("/"))
                .inScenario("partialImport")
                .whenScenarioStateIs("healingFetched")
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Internal Server Error")));

        Fight result = wclClient.importFight("testcode123", 1, testTeam.getId());

        assertThat(result.getImportStatus()).isEqualTo(ImportStatus.PARTIAL);

        // Healing events should still be saved
        List<HealingEvent> healingEvents = healingEventRepository.findByFightIdOrderByTimestampMs(result.getId());
        assertThat(healingEvents).isNotEmpty();

        // Damage events should not be present
        List<DamageEvent> damageEvents = damageEventRepository.findByFightIdOrderByTimestampMs(result.getId());
        assertThat(damageEvents).isEmpty();
    }

    private String loadResource(String path) throws IOException {
        return new String(
                getClass().getResourceAsStream(path).readAllBytes(),
                StandardCharsets.UTF_8
        );
    }
}
