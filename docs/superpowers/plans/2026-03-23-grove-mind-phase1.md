# Grove Mind Symbiosis Engine — Phase 1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a cross-healer fusion analysis app that imports WoW raid logs, detects healing overlaps and gaps, benchmarks against comparable teams, and presents actionable insights through an innovative UI.

**Architecture:** Java 21 + Spring Boot 3 backend with Spring MVC, WebClient for external APIs, and PostgreSQL via JPA + Flyway. React + TypeScript frontend with D3.js visualizations, Tailwind CSS + shadcn/ui, and TanStack Query. Three-wave parallel build: data foundation → integrations + analysis → UI.

**Tech Stack:** Java 21, Spring Boot 3, Spring Data JPA, Flyway, PostgreSQL, WebClient, React 18, TypeScript, D3.js, Tailwind CSS, shadcn/ui, Framer Motion, TanStack Query, Vite, Docker Compose, Testcontainers, WireMock, React Testing Library, Cypress.

**Spec:** `docs/superpowers/specs/2026-03-23-grove-mind-symbiosis-design.md`

---

## File Structure

```
wowwy/
├── docker-compose.yml
├── backend/
│   ├── pom.xml
│   ├── src/main/java/com/grovemind/
│   │   ├── GroveMindApplication.java
│   │   ├── config/
│   │   │   ├── WebClientConfig.java
│   │   │   └── CorsConfig.java
│   │   ├── domain/
│   │   │   ├── model/
│   │   │   │   ├── Team.java
│   │   │   │   ├── Healer.java
│   │   │   │   ├── Fight.java
│   │   │   │   ├── HealingEvent.java
│   │   │   │   ├── CooldownUsage.java
│   │   │   │   ├── OverlapEvent.java
│   │   │   │   ├── GapEvent.java
│   │   │   │   ├── HealerProfile.java
│   │   │   │   ├── BenchmarkCriteria.java
│   │   │   │   ├── BenchmarkFight.java
│   │   │   │   ├── BenchmarkAnalysis.java
│   │   │   │   ├── DamageEvent.java
│   │   │   │   ├── EventType.java           (enum)
│   │   │   │   ├── ImportStatus.java         (enum)
│   │   │   │   └── GapSeverity.java          (enum)
│   │   │   └── repository/
│   │   │       ├── TeamRepository.java
│   │   │       ├── HealerRepository.java
│   │   │       ├── FightRepository.java
│   │   │       ├── HealingEventRepository.java
│   │   │       ├── CooldownUsageRepository.java
│   │   │       ├── DamageEventRepository.java
│   │   │       ├── OverlapEventRepository.java
│   │   │       ├── GapEventRepository.java
│   │   │       ├── HealerProfileRepository.java
│   │   │       ├── BenchmarkCriteriaRepository.java
│   │   │       ├── BenchmarkFightRepository.java
│   │   │       └── BenchmarkAnalysisRepository.java
│   │   ├── integration/
│   │   │   ├── wcl/
│   │   │   │   ├── WclClient.java
│   │   │   │   ├── WclAuthService.java
│   │   │   │   ├── WclFightParser.java
│   │   │   │   └── dto/
│   │   │   │       ├── WclReportResponse.java
│   │   │   │       ├── WclFightResponse.java
│   │   │   │       ├── WclHealingEventResponse.java
│   │   │   │       └── WclDamageEventResponse.java
│   │   │   ├── blizzard/
│   │   │   │   ├── BlizzardClient.java
│   │   │   │   ├── BlizzardAuthService.java
│   │   │   │   └── dto/
│   │   │   │       └── BlizzardCharacterResponse.java
│   │   │   └── raiderio/
│   │   │       ├── RaiderIoClient.java
│   │   │       └── dto/
│   │   │           └── RaiderIoProfileResponse.java
│   │   ├── analysis/
│   │   │   ├── OverlapDetector.java
│   │   │   ├── GapDetector.java
│   │   │   ├── DecisionPointScorer.java
│   │   │   ├── BenchmarkComparator.java
│   │   │   └── PullTrendService.java
│   │   ├── sync/
│   │   │   └── SyncScheduler.java
│   │   └── api/
│   │       ├── controller/
│   │       │   ├── TeamController.java
│   │       │   ├── FightController.java
│   │       │   ├── AnalysisController.java
│   │       │   └── SyncController.java
│   │       └── dto/
│   │           ├── TeamDto.java
│   │           ├── FightSummaryDto.java
│   │           ├── HeatmapDataDto.java
│   │           ├── DecisionPointDto.java
│   │           ├── GapOverlapReportDto.java
│   │           └── ImportRequestDto.java
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── db/migration/
│   │       ├── V1__create_teams_and_healers.sql
│   │       ├── V2__create_fights_and_events.sql
│   │       ├── V3__create_analysis_tables.sql
│   │       ├── V4__create_benchmark_tables.sql
│   │       └── V5__create_phase2_tables.sql
│   └── src/test/java/com/grovemind/
│       ├── domain/repository/
│       │   ├── TeamRepositoryTest.java
│       │   ├── FightRepositoryTest.java
│       │   └── HealingEventRepositoryTest.java
│       ├── integration/
│       │   ├── wcl/WclClientTest.java
│       │   ├── wcl/WclFightParserTest.java
│       │   ├── blizzard/BlizzardClientTest.java
│       │   └── raiderio/RaiderIoClientTest.java
│       └── analysis/
│           ├── OverlapDetectorTest.java
│           ├── GapDetectorTest.java
│           ├── DecisionPointScorerTest.java
│           └── BenchmarkComparatorTest.java
├── frontend/
│   ├── package.json
│   ├── tsconfig.json
│   ├── vite.config.ts
│   ├── tailwind.config.ts
│   ├── index.html
│   ├── src/
│   │   ├── main.tsx
│   │   ├── App.tsx
│   │   ├── api/
│   │   │   ├── client.ts
│   │   │   ├── useTeam.ts
│   │   │   ├── useFights.ts
│   │   │   ├── useHeatmapData.ts
│   │   │   ├── useDecisionPoints.ts
│   │   │   ├── useGapOverlapReport.ts
│   │   │   └── useSyncStatus.ts
│   │   ├── components/
│   │   │   ├── layout/
│   │   │   │   ├── AppShell.tsx
│   │   │   │   ├── Sidebar.tsx
│   │   │   │   └── Header.tsx
│   │   │   ├── grove/
│   │   │   │   ├── GroveCanvas.tsx
│   │   │   │   ├── HealerTree.tsx
│   │   │   │   └── SynergyVine.tsx
│   │   │   ├── heatmap/
│   │   │   │   ├── PressureHeatmap.tsx
│   │   │   │   ├── HeatmapLane.tsx
│   │   │   │   ├── BossTimeline.tsx
│   │   │   │   ├── BenchmarkOverlay.tsx
│   │   │   │   └── PullComparisonToggle.tsx
│   │   │   ├── decision-points/
│   │   │   │   ├── DecisionPointList.tsx
│   │   │   │   ├── DecisionPointCard.tsx
│   │   │   │   └── HeatmapZoom.tsx
│   │   │   └── report/
│   │   │       ├── GapOverlapReport.tsx
│   │   │       ├── OverlapItem.tsx
│   │   │       ├── GapItem.tsx
│   │   │       └── OpportunitiesPositives.tsx
│   │   ├── pages/
│   │   │   ├── GrovePage.tsx
│   │   │   ├── RaidNightPage.tsx
│   │   │   ├── BossPage.tsx
│   │   │   └── FightAnalysisPage.tsx
│   │   ├── lib/
│   │   │   ├── colors.ts            (healer class color palette, colorblind-safe)
│   │   │   └── formatters.ts        (time, numbers, spell names)
│   │   └── types/
│   │       └── api.ts               (shared TypeScript types matching backend DTOs)
│   └── cypress/
│       └── e2e/
│           └── fight-analysis.cy.ts
└── .env.example
```

---

## Wave 1: Data Foundation

This wave is a prerequisite for all others. One subagent handles it.

### Task 1: Project Scaffolding & Docker Compose

**Files:**
- Create: `docker-compose.yml`
- Create: `backend/pom.xml`
- Create: `backend/src/main/java/com/grovemind/GroveMindApplication.java`
- Create: `backend/src/main/resources/application.yml`

**Note:** `.env.example` and `.gitignore` already exist at project root from the design phase.

- [ ] **Step 1: Create docker-compose.yml**

```yaml
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_DB: grovemind
      POSTGRES_USER: grovemind
      POSTGRES_PASSWORD: grovemind_dev
    ports:
      - "5432:5432"
    volumes:
      - pgdata:/var/lib/postgresql/data

volumes:
  pgdata:
```

- [ ] **Step 2: Create pom.xml with Spring Boot 3 + Java 21**

Dependencies needed:
- `spring-boot-starter-web`
- `spring-boot-starter-data-jpa`
- `spring-boot-starter-webflux` (for WebClient only)
- `spring-boot-starter-graphql`
- `flyway-core` + `flyway-database-postgresql`
- `postgresql` driver
- `spring-boot-starter-test`
- `testcontainers` (postgresql)
- `wiremock-spring-boot`
- `spring-boot-docker-compose` (auto-starts Docker Compose in dev)

Java 21, Spring Boot 3.4.x.

- [ ] **Step 3: Create GroveMindApplication.java**

```java
package com.grovemind;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class GroveMindApplication {
    public static void main(String[] args) {
        SpringApplication.run(GroveMindApplication.class, args);
    }
}
```

- [ ] **Step 4: Create application.yml**

```yaml
spring:
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:grovemind}
    username: ${DB_USER:grovemind}
    password: ${DB_PASSWORD:grovemind_dev}
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
  flyway:
    enabled: true
    locations: classpath:db/migration
  docker:
    compose:
      lifecycle-management: start_only

server:
  servlet:
    context-path: /wow1/api

wcl:
  client-id: ${WCL_CLIENT_ID}
  client-secret: ${WCL_CLIENT_SECRET}
  redirect-uri: ${WCL_REDIRECT_URI:http://localhost:5173/wow1/}

blizzard:
  client-id: ${BNET_CLIENT_ID}
  client-secret: ${BNET_CLIENT_SECRET}
```

- [ ] **Step 5: Verify app boots with Docker Compose**

Run: `cd backend && ./mvnw spring-boot:run`
Expected: App starts, PostgreSQL container spins up, Flyway runs (no migrations yet = clean start).

- [ ] **Step 6: Commit**

```bash
git add docker-compose.yml backend/
git commit -m "feat: scaffold Spring Boot 3 backend with Docker Compose PostgreSQL"
```

---

### Task 2: Flyway Migrations

**Files:**
- Create: `backend/src/main/resources/db/migration/V1__create_teams_and_healers.sql`
- Create: `backend/src/main/resources/db/migration/V2__create_fights_and_events.sql`
- Create: `backend/src/main/resources/db/migration/V3__create_analysis_tables.sql`
- Create: `backend/src/main/resources/db/migration/V4__create_benchmark_tables.sql`
- Create: `backend/src/main/resources/db/migration/V5__create_phase2_tables.sql`

- [ ] **Step 1: Create V1 — teams and healers**

```sql
CREATE TABLE teams (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    realm VARCHAR(255),
    region VARCHAR(10),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE healers (
    id BIGSERIAL PRIMARY KEY,
    team_id BIGINT NOT NULL REFERENCES teams(id),
    character_name VARCHAR(255) NOT NULL,
    realm VARCHAR(255),
    region VARCHAR(10),
    class_name VARCHAR(50) NOT NULL,
    spec_name VARCHAR(50) NOT NULL,
    item_level INTEGER,
    blizzard_character_id BIGINT,
    raiderio_profile_url VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_healers_team_id ON healers(team_id);
```

- [ ] **Step 2: Create V2 — fights and healing events**

```sql
CREATE TYPE event_type AS ENUM (
    'direct_heal', 'hot_application', 'hot_tick', 'absorb_apply', 'absorb_consume'
);

CREATE TYPE import_status AS ENUM ('PENDING', 'COMPLETE', 'PARTIAL', 'FAILED');

CREATE TABLE fights (
    id BIGSERIAL PRIMARY KEY,
    team_id BIGINT NOT NULL REFERENCES teams(id),
    wcl_report_code VARCHAR(50) NOT NULL,
    wcl_fight_id INTEGER NOT NULL,
    boss_name VARCHAR(255) NOT NULL,
    boss_id INTEGER,
    difficulty VARCHAR(20),
    raid_size INTEGER,
    duration_ms BIGINT NOT NULL,
    is_kill BOOLEAN NOT NULL,
    start_time TIMESTAMP NOT NULL,
    raid_night_date DATE NOT NULL,
    import_status import_status NOT NULL DEFAULT 'PENDING',
    avg_ilvl NUMERIC(5,1),
    phase_timings JSONB,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE(wcl_report_code, wcl_fight_id)
);

CREATE INDEX idx_fights_team_id ON fights(team_id);
CREATE INDEX idx_fights_raid_night ON fights(raid_night_date);
CREATE INDEX idx_fights_boss ON fights(boss_name, team_id);

CREATE TABLE healing_events (
    id BIGSERIAL PRIMARY KEY,
    fight_id BIGINT NOT NULL REFERENCES fights(id) ON DELETE CASCADE,
    healer_id BIGINT NOT NULL REFERENCES healers(id),
    target_player VARCHAR(255) NOT NULL,
    spell_id INTEGER NOT NULL,
    spell_name VARCHAR(255) NOT NULL,
    event_type event_type NOT NULL,
    timestamp_ms BIGINT NOT NULL,
    amount INTEGER NOT NULL DEFAULT 0,
    overheal INTEGER NOT NULL DEFAULT 0,
    is_cooldown BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_healing_events_fight_id ON healing_events(fight_id);
CREATE INDEX idx_healing_events_healer_id ON healing_events(healer_id);
CREATE INDEX idx_healing_events_timestamp ON healing_events(fight_id, timestamp_ms);

CREATE TABLE cooldown_usage (
    id BIGSERIAL PRIMARY KEY,
    fight_id BIGINT NOT NULL REFERENCES fights(id) ON DELETE CASCADE,
    healer_id BIGINT NOT NULL REFERENCES healers(id),
    spell_id INTEGER NOT NULL,
    spell_name VARCHAR(255) NOT NULL,
    timestamp_ms BIGINT NOT NULL,
    target_player VARCHAR(255)
);

CREATE INDEX idx_cooldown_usage_fight_id ON cooldown_usage(fight_id);

CREATE TABLE damage_events (
    id BIGSERIAL PRIMARY KEY,
    fight_id BIGINT NOT NULL REFERENCES fights(id) ON DELETE CASCADE,
    target_player VARCHAR(255) NOT NULL,
    source_name VARCHAR(255) NOT NULL,
    source_is_boss BOOLEAN NOT NULL DEFAULT FALSE,
    spell_id INTEGER NOT NULL,
    spell_name VARCHAR(255) NOT NULL,
    timestamp_ms BIGINT NOT NULL,
    amount INTEGER NOT NULL DEFAULT 0,
    overkill INTEGER NOT NULL DEFAULT 0,
    hp_remaining_pct NUMERIC(5,2)
);

CREATE INDEX idx_damage_events_fight_id ON damage_events(fight_id);
CREATE INDEX idx_damage_events_timestamp ON damage_events(fight_id, timestamp_ms);
CREATE INDEX idx_damage_events_target ON damage_events(fight_id, target_player, timestamp_ms);
```

- [ ] **Step 3: Create V3 — analysis tables**

```sql
CREATE TYPE gap_severity AS ENUM ('DEATH', 'SUB_20', 'SUB_40');

CREATE TABLE overlap_events (
    id BIGSERIAL PRIMARY KEY,
    fight_id BIGINT NOT NULL REFERENCES fights(id) ON DELETE CASCADE,
    timestamp_ms BIGINT NOT NULL,
    damage_event_description VARCHAR(500),
    healer_ids BIGINT[] NOT NULL,
    cooldowns_used VARCHAR[] NOT NULL,
    wasted_healing INTEGER NOT NULL DEFAULT 0,
    overheal_total INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX idx_overlap_events_fight_id ON overlap_events(fight_id);

CREATE TABLE gap_events (
    id BIGSERIAL PRIMARY KEY,
    fight_id BIGINT NOT NULL REFERENCES fights(id) ON DELETE CASCADE,
    timestamp_ms BIGINT NOT NULL,
    target_player VARCHAR(255) NOT NULL,
    hp_percentage_low NUMERIC(5,2) NOT NULL,
    severity gap_severity NOT NULL,
    resulted_in_death BOOLEAN NOT NULL DEFAULT FALSE,
    response_delay_ms INTEGER
);

CREATE INDEX idx_gap_events_fight_id ON gap_events(fight_id);

CREATE TABLE healer_profiles (
    id BIGSERIAL PRIMARY KEY,
    healer_id BIGINT NOT NULL REFERENCES healers(id),
    fight_id BIGINT NOT NULL REFERENCES fights(id) ON DELETE CASCADE,
    positives JSONB NOT NULL DEFAULT '[]',
    opportunities JSONB NOT NULL DEFAULT '[]',
    overlap_count INTEGER NOT NULL DEFAULT 0,
    gap_count INTEGER NOT NULL DEFAULT 0,
    cooldown_efficiency_pct NUMERIC(5,2),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_healer_profiles_healer_id ON healer_profiles(healer_id);
```

- [ ] **Step 4: Create V4 — benchmark tables**

```sql
CREATE TABLE benchmark_criteria (
    id BIGSERIAL PRIMARY KEY,
    team_id BIGINT NOT NULL REFERENCES teams(id),
    boss_name VARCHAR(255) NOT NULL,
    difficulty VARCHAR(20) NOT NULL,
    raid_size INTEGER NOT NULL,
    ilvl_min NUMERIC(5,1),
    ilvl_max NUMERIC(5,1),
    healer_classes VARCHAR[] NOT NULL,
    healer_count_min INTEGER NOT NULL,
    healer_count_max INTEGER NOT NULL,
    kill_time_min_ms BIGINT,
    kill_time_max_ms BIGINT,
    patch_season VARCHAR(50),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE benchmark_fights (
    id BIGSERIAL PRIMARY KEY,
    criteria_id BIGINT NOT NULL REFERENCES benchmark_criteria(id) ON DELETE CASCADE,
    wcl_report_code VARCHAR(50) NOT NULL,
    wcl_fight_id INTEGER NOT NULL,
    boss_name VARCHAR(255) NOT NULL,
    duration_ms BIGINT NOT NULL,
    avg_ilvl NUMERIC(5,1),
    healer_comp VARCHAR[] NOT NULL,
    cooldown_timeline JSONB NOT NULL DEFAULT '[]',
    healing_distribution JSONB NOT NULL DEFAULT '{}',
    fetched_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE(wcl_report_code, wcl_fight_id)
);

CREATE INDEX idx_benchmark_fights_criteria ON benchmark_fights(criteria_id);

CREATE TABLE benchmark_analysis (
    id BIGSERIAL PRIMARY KEY,
    criteria_id BIGINT NOT NULL REFERENCES benchmark_criteria(id) ON DELETE CASCADE,
    avg_cooldown_timeline JSONB NOT NULL DEFAULT '[]',
    avg_healing_distribution JSONB NOT NULL DEFAULT '{}',
    sample_size INTEGER NOT NULL DEFAULT 0,
    computed_at TIMESTAMP NOT NULL DEFAULT NOW()
);
```

- [ ] **Step 5: Create V5 — Phase 2 placeholder tables**

```sql
-- Phase 2 tables: created now for schema completeness, domain code deferred
CREATE TABLE plans (
    id BIGSERIAL PRIMARY KEY,
    team_id BIGINT NOT NULL REFERENCES teams(id),
    boss_name VARCHAR(255) NOT NULL,
    assignments JSONB NOT NULL DEFAULT '{}',
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE plan_diffs (
    id BIGSERIAL PRIMARY KEY,
    plan_id BIGINT NOT NULL REFERENCES plans(id) ON DELETE CASCADE,
    fight_id BIGINT NOT NULL REFERENCES fights(id) ON DELETE CASCADE,
    diff_data JSONB NOT NULL DEFAULT '{}',
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
```

- [ ] **Step 6: Verify migrations run cleanly**

Run: `cd backend && ./mvnw spring-boot:run`
Expected: Flyway runs V1-V5 successfully, app starts with `validate` mode passing.

- [ ] **Step 7: Commit**

```bash
git add backend/src/main/resources/db/migration/
git commit -m "feat: add Flyway migrations V1-V5 for all Phase 1 + Phase 2 tables"
```

---

### Task 3: Domain Models (Entities)

**Files:**
- Create: `backend/src/main/java/com/grovemind/domain/model/EventType.java`
- Create: `backend/src/main/java/com/grovemind/domain/model/ImportStatus.java`
- Create: `backend/src/main/java/com/grovemind/domain/model/GapSeverity.java`
- Create: `backend/src/main/java/com/grovemind/domain/model/Team.java`
- Create: `backend/src/main/java/com/grovemind/domain/model/Healer.java`
- Create: `backend/src/main/java/com/grovemind/domain/model/Fight.java`
- Create: `backend/src/main/java/com/grovemind/domain/model/HealingEvent.java`
- Create: `backend/src/main/java/com/grovemind/domain/model/CooldownUsage.java`
- Create: `backend/src/main/java/com/grovemind/domain/model/OverlapEvent.java`
- Create: `backend/src/main/java/com/grovemind/domain/model/GapEvent.java`
- Create: `backend/src/main/java/com/grovemind/domain/model/HealerProfile.java`
- Create: `backend/src/main/java/com/grovemind/domain/model/BenchmarkCriteria.java`
- Create: `backend/src/main/java/com/grovemind/domain/model/BenchmarkFight.java`
- Create: `backend/src/main/java/com/grovemind/domain/model/DamageEvent.java`
- Create: `backend/src/main/java/com/grovemind/domain/model/BenchmarkAnalysis.java`

- [ ] **Step 1: Create enums**

```java
// EventType.java
package com.grovemind.domain.model;

public enum EventType {
    direct_heal, hot_application, hot_tick, absorb_apply, absorb_consume
}

// ImportStatus.java
package com.grovemind.domain.model;

public enum ImportStatus {
    PENDING, COMPLETE, PARTIAL, FAILED
}

// GapSeverity.java
package com.grovemind.domain.model;

public enum GapSeverity {
    DEATH, SUB_20, SUB_40
}
```

- [ ] **Step 2: Create Team and Healer entities**

`Team.java`: fields — `id`, `name`, `realm`, `region`, `createdAt`, `updatedAt`. `@OneToMany` to `Healer`.

`Healer.java`: fields — `id`, `teamId` (FK), `characterName`, `realm`, `region`, `className`, `specName`, `itemLevel`, `blizzardCharacterId`, `raiderioProfileUrl`, `createdAt`, `updatedAt`. `@ManyToOne` to `Team`.

- [ ] **Step 3: Create Fight and HealingEvent entities**

`Fight.java`: fields — `id`, `teamId` (FK), `wclReportCode`, `wclFightId`, `bossName`, `bossId`, `difficulty`, `raidSize`, `durationMs`, `isKill`, `startTime`, `raidNightDate`, `importStatus` (enum), `avgIlvl`, `phaseTimings` (JSONB stored as `String`). Use `@Enumerated(EnumType.STRING)` for `importStatus`. Use `@JdbcTypeCode(SqlTypes.JSON)` for `phaseTimings`.

`HealingEvent.java`: fields — `id`, `fightId` (FK), `healerId` (FK), `targetPlayer`, `spellId`, `spellName`, `eventType` (enum), `timestampMs`, `amount`, `overheal`, `isCooldown`.

- [ ] **Step 4: Create CooldownUsage and DamageEvent entities**

`CooldownUsage.java`: fields — `id`, `fightId` (FK), `healerId` (FK), `spellId`, `spellName`, `timestampMs`, `targetPlayer`.

`DamageEvent.java`: fields — `id`, `fightId` (FK), `targetPlayer`, `sourceName`, `sourceIsBoss`, `spellId`, `spellName`, `timestampMs`, `amount`, `overkill`, `hpRemainingPct`. This table is critical for the analysis engine — it provides the boss damage events and player HP tracking needed by overlap detection (identifying raid damage > 30% of max HP) and gap detection (tracking when players drop below 40% HP).

- [ ] **Step 5: Create analysis entities (OverlapEvent, GapEvent, HealerProfile)**

`OverlapEvent.java`: fields — `id`, `fightId` (FK), `timestampMs`, `damageEventDescription`, `healerIds` (array stored as `List<Long>`), `cooldownsUsed` (array as `List<String>`), `wastedHealing`, `overhealTotal`.

`GapEvent.java`: fields — `id`, `fightId` (FK), `timestampMs`, `targetPlayer`, `hpPercentageLow`, `severity` (enum), `resultedInDeath`, `responseDelayMs`.

`HealerProfile.java`: fields — `id`, `healerId` (FK), `fightId` (FK), `positives` (JSONB), `opportunities` (JSONB), `overlapCount`, `gapCount`, `cooldownEfficiencyPct`, `createdAt`.

- [ ] **Step 6: Create benchmark entities**

`BenchmarkCriteria.java`: fields — `id`, `teamId` (FK), `bossName`, `difficulty`, `raidSize`, `ilvlMin`, `ilvlMax`, `healerClasses` (array), `healerCountMin`, `healerCountMax`, `killTimeMinMs`, `killTimeMaxMs`, `patchSeason`, `createdAt`.

`BenchmarkFight.java`: fields — `id`, `criteriaId` (FK), `wclReportCode`, `wclFightId`, `bossName`, `durationMs`, `avgIlvl`, `healerComp` (array), `cooldownTimeline` (JSONB), `healingDistribution` (JSONB), `fetchedAt`.

`BenchmarkAnalysis.java`: fields — `id`, `criteriaId` (FK), `avgCooldownTimeline` (JSONB), `avgHealingDistribution` (JSONB), `sampleSize`, `computedAt`.

- [ ] **Step 7: Verify entities compile and app starts**

Run: `cd backend && ./mvnw compile`
Expected: Compiles cleanly with no errors.

Run: `cd backend && ./mvnw spring-boot:run`
Expected: Hibernate validation passes against Flyway-created schema.

- [ ] **Step 8: Commit**

```bash
git add backend/src/main/java/com/grovemind/domain/model/
git commit -m "feat: add JPA entity classes for all Phase 1 domain models"
```

---

### Task 4: Repository Layer

**Files:**
- Create: `backend/src/main/java/com/grovemind/domain/repository/TeamRepository.java`
- Create: `backend/src/main/java/com/grovemind/domain/repository/HealerRepository.java`
- Create: `backend/src/main/java/com/grovemind/domain/repository/FightRepository.java`
- Create: `backend/src/main/java/com/grovemind/domain/repository/HealingEventRepository.java`
- Create: `backend/src/main/java/com/grovemind/domain/repository/DamageEventRepository.java`
- Create: `backend/src/main/java/com/grovemind/domain/repository/CooldownUsageRepository.java`
- Create: `backend/src/main/java/com/grovemind/domain/repository/OverlapEventRepository.java`
- Create: `backend/src/main/java/com/grovemind/domain/repository/GapEventRepository.java`
- Create: `backend/src/main/java/com/grovemind/domain/repository/HealerProfileRepository.java`
- Create: `backend/src/main/java/com/grovemind/domain/repository/BenchmarkCriteriaRepository.java`
- Create: `backend/src/main/java/com/grovemind/domain/repository/BenchmarkFightRepository.java`
- Create: `backend/src/main/java/com/grovemind/domain/repository/BenchmarkAnalysisRepository.java`

- [ ] **Step 1: Write repository test for TeamRepository**

```java
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class TeamRepositoryTest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private TeamRepository teamRepository;

    @Test
    void shouldSaveAndFindTeam() {
        Team team = new Team();
        team.setName("Symbiosis");
        team.setRealm("Illidan");
        team.setRegion("US");
        Team saved = teamRepository.save(team);
        assertThat(saved.getId()).isNotNull();
        assertThat(teamRepository.findById(saved.getId())).isPresent();
    }
}
```

- [ ] **Step 2: Run test to verify it fails (repository not yet created)**

Run: `cd backend && ./mvnw test -pl . -Dtest=TeamRepositoryTest`
Expected: FAIL — `TeamRepository` not found.

- [ ] **Step 3: Create all repository interfaces**

Each is a `JpaRepository<Entity, Long>` with custom query methods:

- `TeamRepository` — standard CRUD
- `HealerRepository` — `findByTeamId(Long teamId)`
- `FightRepository` — `findByTeamIdAndRaidNightDateOrderByStartTime(Long teamId, LocalDate date)`, `findByTeamIdAndBossNameOrderByStartTime(Long teamId, String bossName)`
- `HealingEventRepository` — `findByFightIdOrderByTimestampMs(Long fightId)`, `findByFightIdAndHealerId(Long fightId, Long healerId)`
- `CooldownUsageRepository` — `findByFightIdOrderByTimestampMs(Long fightId)`
- `DamageEventRepository` — `findByFightIdOrderByTimestampMs(Long fightId)`, `findByFightIdAndSourceIsBossTrue(Long fightId)`, `findByFightIdAndTargetPlayerOrderByTimestampMs(Long fightId, String targetPlayer)`
- `OverlapEventRepository` — `findByFightIdOrderByTimestampMs(Long fightId)`
- `GapEventRepository` — `findByFightIdOrderByTimestampMs(Long fightId)`
- `HealerProfileRepository` — `findByHealerIdAndFightId(Long healerId, Long fightId)`, `findByFightId(Long fightId)`
- `BenchmarkCriteriaRepository` — `findByTeamIdAndBossName(Long teamId, String bossName)`
- `BenchmarkFightRepository` — `findByCriteriaId(Long criteriaId)`
- `BenchmarkAnalysisRepository` — `findByCriteriaId(Long criteriaId)`

- [ ] **Step 4: Run test to verify it passes**

Run: `cd backend && ./mvnw test -pl . -Dtest=TeamRepositoryTest`
Expected: PASS

- [ ] **Step 5: Write and run FightRepository test**

Test `findByTeamIdAndRaidNightDateOrderByStartTime` — create a team, create 3 fights on the same date, verify they come back ordered.

Run: `cd backend && ./mvnw test -pl . -Dtest=FightRepositoryTest`
Expected: PASS

- [ ] **Step 6: Write and run HealingEventRepository test**

Test `findByFightIdOrderByTimestampMs` — create a fight with 5 healing events at different timestamps, verify ordering.

Run: `cd backend && ./mvnw test -pl . -Dtest=HealingEventRepositoryTest`
Expected: PASS

- [ ] **Step 7: Commit**

```bash
git add backend/src/main/java/com/grovemind/domain/repository/ backend/src/test/
git commit -m "feat: add Spring Data JPA repositories with Testcontainers integration tests"
```

---

### Task 5: Frontend Scaffolding

**Files:**
- Create: `frontend/package.json`
- Create: `frontend/vite.config.ts`
- Create: `frontend/tsconfig.json`
- Create: `frontend/tailwind.config.ts`
- Create: `frontend/index.html`
- Create: `frontend/src/main.tsx`
- Create: `frontend/src/App.tsx`
- Create: `frontend/src/lib/colors.ts`
- Create: `frontend/src/types/api.ts`

- [ ] **Step 1: Initialize frontend with Vite + React + TypeScript**

Run: `cd frontend && npm create vite@latest . -- --template react-ts`

- [ ] **Step 2: Install dependencies**

Run:
```bash
cd frontend && npm install \
  d3 @types/d3 \
  tailwindcss @tailwindcss/vite \
  framer-motion \
  @tanstack/react-query \
  react-router-dom \
  lucide-react \
  clsx tailwind-merge
```

- [ ] **Step 3: Configure Vite with base path and API proxy**

```typescript
// vite.config.ts
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

export default defineConfig({
  plugins: [react(), tailwindcss()],
  base: '/wow1/',
  server: {
    port: 5173,
    proxy: {
      '/wow1/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
});
```

- [ ] **Step 4: Set up Tailwind and shadcn/ui**

Follow shadcn/ui init for Vite + React + TypeScript. Configure with the nature/grove color palette.

- [ ] **Step 5: Create healer class colors (colorblind-friendly)**

```typescript
// src/lib/colors.ts
// Colorblind-safe palette using distinct hues + patterns
export const HEALER_COLORS = {
  'Restoration Druid': { color: '#2ca02c', pattern: 'solid', label: 'Druid' },
  'Discipline Priest': { color: '#d4a017', pattern: 'dashed', label: 'Disc' },
  'Restoration Shaman': { color: '#1f77b4', pattern: 'dotted', label: 'Shaman' },
  'Holy Paladin': { color: '#e8e8e8', pattern: 'solid', label: 'Paladin' },
  'Preservation Evoker': { color: '#9467bd', pattern: 'dash-dot', label: 'Evoker' },
} as const;

export type HealerSpec = keyof typeof HEALER_COLORS;
```

- [ ] **Step 6: Create formatters utility**

```typescript
// src/lib/formatters.ts
export function formatFightTime(ms: number): string {
  const totalSeconds = Math.floor(ms / 1000);
  const minutes = Math.floor(totalSeconds / 60);
  const seconds = totalSeconds % 60;
  return `${minutes}:${seconds.toString().padStart(2, '0')}`;
}

export function formatHealing(amount: number): string {
  if (amount >= 1_000_000) return `${(amount / 1_000_000).toFixed(1)}M`;
  if (amount >= 1_000) return `${(amount / 1_000).toFixed(1)}K`;
  return amount.toString();
}

export function formatPercentage(value: number): string {
  return `${Math.round(value * 100)}%`;
}
```

- [ ] **Step 7: Create shared TypeScript API types**

```typescript
// src/types/api.ts
export interface TeamDto {
  id: number;
  name: string;
  realm: string;
  region: string;
  healers: HealerDto[];
}

export interface HealerDto {
  id: number;
  characterName: string;
  className: string;
  specName: string;
  itemLevel: number;
}

export interface FightSummaryDto {
  id: number;
  bossName: string;
  difficulty: string;
  durationMs: number;
  isKill: boolean;
  startTime: string;
  raidNightDate: string;
  importStatus: 'PENDING' | 'COMPLETE' | 'PARTIAL' | 'FAILED';
  pullNumber: number;
}

export interface HeatmapDataDto {
  fightId: number;
  durationMs: number;
  lanes: HeatmapLaneDto[];
  bossEvents: BossEventDto[];
  phaseMarkers: PhaseMarkerDto[];
  benchmarkBaseline?: HeatmapLaneDto[];
}

export interface HeatmapLaneDto {
  healerId: number;
  healerName: string;
  specName: string;
  dataPoints: HeatmapPointDto[];
}

export interface HeatmapPointDto {
  timestampMs: number;
  healingPressure: number;  // 0-1 normalized
  isOverlap: boolean;
}

export interface BossEventDto {
  timestampMs: number;
  description: string;
  damageAmount: number;
}

export interface PhaseMarkerDto {
  timestampMs: number;
  phaseName: string;
}

export interface DecisionPointDto {
  id: number;
  timestampMs: number;
  compositeScore: number;
  raidHealthDelta: number;
  description: string;
  healerActions: HealerActionDto[];
  benchmarkActions?: HealerActionDto[];
  overlapDetected: boolean;
  gapDetected: boolean;
  persistentAcrossPulls: boolean;
}

export interface HealerActionDto {
  healerName: string;
  specName: string;
  action: string;
  spellName: string;
}

export interface GapOverlapReportDto {
  fightId: number;
  overlaps: OverlapItemDto[];
  gaps: GapItemDto[];
  healerOpportunities: HealerOpportunitiesDto[];
}

export interface OverlapItemDto {
  timestampMs: number;
  description: string;
  healersInvolved: string[];
  cooldownsUsed: string[];
  wastedHealing: number;
  pullTrend: 'improving' | 'worsening' | 'stable' | 'new';
}

export interface GapItemDto {
  timestampMs: number;
  targetPlayer: string;
  severity: 'DEATH' | 'SUB_20' | 'SUB_40';
  resultedInDeath: boolean;
  description: string;
  pullTrend: 'improving' | 'worsening' | 'stable' | 'new';
}

export interface HealerOpportunitiesDto {
  healerName: string;
  specName: string;
  positives: string[];
  opportunities: string[];
}
```

- [ ] **Step 7: Create basic App.tsx with React Router**

```tsx
// src/App.tsx
import { BrowserRouter, Routes, Route } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';

const queryClient = new QueryClient();

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter basename="/wow1">
        <Routes>
          <Route path="/" element={<div>Grove Mind — Coming Soon</div>} />
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  );
}
```

- [ ] **Step 8: Verify frontend starts**

Run: `cd frontend && npm run dev`
Expected: App loads at `http://localhost:5173/wow1/` showing "Grove Mind — Coming Soon".

- [ ] **Step 9: Commit**

```bash
git add frontend/
git commit -m "feat: scaffold React + TypeScript frontend with Vite, Tailwind, and shared types"
```

---

## Wave 2: Integrations & Analysis Engine (Parallel)

Wave 2 has 4 independent subagents that can run in parallel. They all depend on Wave 1 being complete.

### Task 6: WCL Integration (Subagent A)

**Files:**
- Create: `backend/src/main/java/com/grovemind/config/WebClientConfig.java`
- Create: `backend/src/main/java/com/grovemind/integration/wcl/WclAuthService.java`
- Create: `backend/src/main/java/com/grovemind/integration/wcl/WclClient.java`
- Create: `backend/src/main/java/com/grovemind/integration/wcl/WclFightParser.java`
- Create: `backend/src/main/java/com/grovemind/integration/wcl/dto/WclReportResponse.java`
- Create: `backend/src/main/java/com/grovemind/integration/wcl/dto/WclFightResponse.java`
- Create: `backend/src/main/java/com/grovemind/integration/wcl/dto/WclHealingEventResponse.java`
- Create: `backend/src/main/java/com/grovemind/integration/wcl/dto/WclDamageEventResponse.java`
- Create: `backend/src/test/java/com/grovemind/integration/wcl/WclClientTest.java`
- Create: `backend/src/test/java/com/grovemind/integration/wcl/WclFightParserTest.java`
- Create: `backend/src/test/resources/wcl/` (test fixture JSON files)

- [ ] **Step 1: Create WebClientConfig**

Configure a `WebClient` bean for WCL's GraphQL API at `https://www.warcraftlogs.com/api/v2/client`. Include `Authorization: Bearer <token>` header via a filter that calls `WclAuthService` for the current token.

- [ ] **Step 2: Write test for WclAuthService (OAuth2 client credentials)**

Test that `WclAuthService.getAccessToken()` calls WCL's OAuth endpoint with client_id and client_secret, caches the token, and refreshes when expired. Use WireMock to mock the OAuth endpoint.

- [ ] **Step 3: Run test to verify it fails**

Run: `cd backend && ./mvnw test -Dtest=WclAuthServiceTest`
Expected: FAIL

- [ ] **Step 4: Implement WclAuthService**

OAuth2 client credentials flow against `https://www.warcraftlogs.com/oauth/token`. Cache token in memory with expiry tracking. Use `WebClient` to POST for token.

- [ ] **Step 5: Run test to verify it passes**

Run: `cd backend && ./mvnw test -Dtest=WclAuthServiceTest`
Expected: PASS

- [ ] **Step 6: Create WCL DTO records**

Record classes for GraphQL response shapes:
- `WclReportResponse` — report metadata (title, start time, fights list)
- `WclFightResponse` — fight within a report (id, boss, start/end time, kill, difficulty)
- `WclHealingEventResponse` — healing event (timestamp, sourceID, targetID, ability, amount, overheal, type)
- `WclDamageEventResponse` — damage event (timestamp, sourceID, targetID, ability, amount, overkill, hitPoints, maxHitPoints). Used to track boss damage events and player HP for the analysis engine.

- [ ] **Step 7: Write test for WclFightParser**

Create test fixture files in `src/test/resources/wcl/` containing sample WCL GraphQL responses (anonymized). Test that `WclFightParser.parseHealingEvents(wclResponse)` produces the correct list of `HealingEvent` entities with proper `eventType` mapping, `isCooldown` detection, and timestamp normalization.

Include test cases for:
- Direct heals mapping to `direct_heal`
- HoT applications vs ticks
- Disc Priest absorbs mapping to `absorb_apply` / `absorb_consume`
- Major cooldown detection (Tranquility spell ID = 740, Spirit Link Totem = 98008, etc.)
- Damage-taken events parsed into `DamageEvent` entities with `sourceIsBoss` flag, `hpRemainingPct` computed from hitPoints/maxHitPoints
- Boss ability identification (source is boss NPC)

- [ ] **Step 8: Run test to verify it fails**

Run: `cd backend && ./mvnw test -Dtest=WclFightParserTest`
Expected: FAIL

- [ ] **Step 9: Implement WclFightParser**

Parse WCL GraphQL responses into `HealingEvent` and `DamageEvent` entities. Map WCL event types to our `EventType` enum. Detect major cooldowns by spell ID lookup (maintain a static set of known raid cooldown spell IDs per class). Normalize timestamps to fight-relative milliseconds. For damage events, compute `hpRemainingPct` from WCL's hitPoints/maxHitPoints fields and set `sourceIsBoss` based on source NPC type.

- [ ] **Step 10: Run test to verify it passes**

Run: `cd backend && ./mvnw test -Dtest=WclFightParserTest`
Expected: PASS

- [ ] **Step 11: Write test for WclClient.importFight()**

Test end-to-end: given a report code and fight ID, `WclClient` calls the GraphQL API, gets the response, passes it through `WclFightParser`, and saves `Fight` + `HealingEvent` + `CooldownUsage` + `DamageEvent` entities to the database. Use WireMock for the GraphQL endpoint and Testcontainers for PostgreSQL.

- [ ] **Step 12: Run test to verify it fails**

Run: `cd backend && ./mvnw test -Dtest=WclClientTest`
Expected: FAIL

- [ ] **Step 13: Implement WclClient**

Methods:
- `importReport(String reportCode)` — fetch report metadata, return list of fights
- `importFight(String reportCode, int fightId, Long teamId)` — fetch healing events for a fight, parse, save to DB. Set `importStatus = COMPLETE` on success, `PARTIAL` on partial data, `FAILED` on error.
- `searchBenchmarkKills(BenchmarkCriteria criteria)` — query WCL public rankings for comparable kills. Return list of `BenchmarkFight` entities.

Include rate limit tracking: count points consumed, pause if approaching 80% of hourly budget.

- [ ] **Step 14: Run test to verify it passes**

Run: `cd backend && ./mvnw test -Dtest=WclClientTest`
Expected: PASS

- [ ] **Step 15: Commit**

```bash
git add backend/src/main/java/com/grovemind/integration/wcl/ backend/src/main/java/com/grovemind/config/WebClientConfig.java backend/src/test/
git commit -m "feat: add WCL GraphQL integration with OAuth2, fight parser, and benchmark search"
```

---

### Task 7: Blizzard + Raider.io Integration (Subagent B)

**Files:**
- Create: `backend/src/main/java/com/grovemind/integration/blizzard/BlizzardAuthService.java`
- Create: `backend/src/main/java/com/grovemind/integration/blizzard/BlizzardClient.java`
- Create: `backend/src/main/java/com/grovemind/integration/blizzard/dto/BlizzardCharacterResponse.java`
- Create: `backend/src/main/java/com/grovemind/integration/raiderio/RaiderIoClient.java`
- Create: `backend/src/main/java/com/grovemind/integration/raiderio/dto/RaiderIoProfileResponse.java`
- Create: `backend/src/main/java/com/grovemind/sync/SyncScheduler.java`
- Create: `backend/src/test/java/com/grovemind/integration/blizzard/BlizzardClientTest.java`
- Create: `backend/src/test/java/com/grovemind/integration/raiderio/RaiderIoClientTest.java`

- [ ] **Step 1: Write test for BlizzardAuthService**

Same pattern as WCL: OAuth2 client credentials against `https://oauth.battle.net/token`. WireMock the endpoint. Test token caching and refresh.

- [ ] **Step 2: Run test, verify fails**
- [ ] **Step 3: Implement BlizzardAuthService**
- [ ] **Step 4: Run test, verify passes**

- [ ] **Step 5: Create Blizzard DTO records**

`BlizzardCharacterResponse` — character name, realm, level, class, spec, item_level, active talents.

- [ ] **Step 6: Write test for BlizzardClient.fetchCharacter()**

Given a character name + realm + region, mock the Blizzard API response, verify it returns correct `Healer` field updates (item level, spec, etc.).

- [ ] **Step 7: Run test, verify fails**
- [ ] **Step 8: Implement BlizzardClient**

Methods:
- `fetchCharacter(String name, String realm, String region)` → `BlizzardCharacterResponse`
- `refreshHealer(Healer healer)` — fetch character data and update the healer entity

- [ ] **Step 9: Run test, verify passes**

- [ ] **Step 10: Create Raider.io DTO and write test for RaiderIoClient**

`RaiderIoProfileResponse` — character score, raid progression, best perf avg.

Mock `https://raider.io/api/v1/characters/profile` with WireMock. Test that `RaiderIoClient.fetchProfile()` returns correct data.

- [ ] **Step 11: Run test, verify fails**
- [ ] **Step 12: Implement RaiderIoClient**

Methods:
- `fetchProfile(String name, String realm, String region)` → `RaiderIoProfileResponse`

No auth needed. Standard backoff on 429 responses.

- [ ] **Step 13: Run test, verify passes**

- [ ] **Step 14: Implement SyncScheduler**

```java
@Component
public class SyncScheduler {
    // Runs Tuesday and Friday at 6 AM
    @Scheduled(cron = "0 0 6 * * TUE,FRI")
    public void syncAll() {
        // 1. Refresh all healer character data via Blizzard API
        // 2. Refresh raider.io profiles
        // 3. Fetch new WCL reports for the team
        // 4. Fetch new benchmark kills for active benchmark criteria
    }
}
```

- [ ] **Step 15: Commit**

```bash
git add backend/src/main/java/com/grovemind/integration/blizzard/ backend/src/main/java/com/grovemind/integration/raiderio/ backend/src/main/java/com/grovemind/sync/ backend/src/test/
git commit -m "feat: add Blizzard + Raider.io integrations and sync scheduler"
```

---

### Task 8: Analysis Engine (Subagent C)

**Files:**
- Create: `backend/src/main/java/com/grovemind/analysis/OverlapDetector.java`
- Create: `backend/src/main/java/com/grovemind/analysis/GapDetector.java`
- Create: `backend/src/main/java/com/grovemind/analysis/DecisionPointScorer.java`
- Create: `backend/src/main/java/com/grovemind/analysis/BenchmarkComparator.java`
- Create: `backend/src/test/java/com/grovemind/analysis/OverlapDetectorTest.java`
- Create: `backend/src/test/java/com/grovemind/analysis/GapDetectorTest.java`
- Create: `backend/src/test/java/com/grovemind/analysis/DecisionPointScorerTest.java`
- Create: `backend/src/test/java/com/grovemind/analysis/BenchmarkComparatorTest.java`
- Create: `backend/src/test/resources/analysis/` (golden file test fixtures)

**Reference:** See spec section "Overlap & Gap Detection Algorithms" for exact parameters.

- [ ] **Step 1: Write golden-file test for OverlapDetector**

Create test fixture: a fight with 5 healers, known damage events, and known cooldown usage. Expected output: list of `OverlapEvent` entities with exact timestamps and healer IDs.

Test cases:
1. **Clear overlap** — Tranq + Barrier fired within 2 seconds of same damage spike → detected
2. **No overlap** — Only one cooldown used → not detected
3. **Absorb overlap** — Disc Barrier (absorb_apply before damage) + Tranq (direct heal after damage) → detected as overlap
4. **Below threshold** — Damage spike < 30% raid HP → no overlap analysis triggered

- [ ] **Step 2: Run test, verify fails**

Run: `cd backend && ./mvnw test -Dtest=OverlapDetectorTest`
Expected: FAIL

- [ ] **Step 3: Implement OverlapDetector**

Algorithm (from spec):
1. Scan `healing_events` for the fight, bucketed by 3-second windows
2. Identify damage events where total raid damage > 30% of raid max HP (this data comes from the fight's boss damage events — passed in as a parameter)
3. For each damage event, collect cooldowns in [-2s, +5s] window
4. If 2+ cooldowns found, create `OverlapEvent` with wasted healing estimate
5. Handle absorbs: `absorb_apply` events before damage + `absorb_consume` during damage count as a response

- [ ] **Step 4: Run test, verify passes**

Run: `cd backend && ./mvnw test -Dtest=OverlapDetectorTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/grovemind/analysis/OverlapDetector.java backend/src/test/
git commit -m "feat: implement overlap detection with configurable window and absorb handling"
```

- [ ] **Step 6: Write golden-file test for GapDetector**

Test cases:
1. **Clear gap** — Player drops to 30% HP, no heal within 3 seconds → gap detected, severity SUB_40
2. **Gap with death** — Player drops to 15% then dies → gap detected, severity DEATH
3. **No gap** — Player drops to 35% but healer responds with direct heal in 1.5 seconds → not a gap
4. **HoT tick coverage** — Player drops to 38% but existing HoT ticks are healing them → not a gap (passive coverage counts)
5. **Intentional response only** — Player at 35%, only passive HoT ticks rolling but no new cast → this IS a gap (spec says gap is about intentional response)

- [ ] **Step 7: Run test, verify fails**
- [ ] **Step 8: Implement GapDetector**

Algorithm (from spec):
1. Track player HP over time (derived from damage-taken and healing-received events)
2. When any player drops below 40% HP, start a 3-second response window
3. Check for direct heals or new HoT applications (not existing HoT ticks) to that target
4. If no intentional response, create `GapEvent` with severity scoring

- [ ] **Step 9: Run test, verify passes**
- [ ] **Step 10: Commit**

```bash
git add backend/src/main/java/com/grovemind/analysis/GapDetector.java backend/src/test/
git commit -m "feat: implement gap detection with severity scoring and response window"
```

- [ ] **Step 11: Write golden-file test for DecisionPointScorer**

Test a fight with known:
- Raid health deltas at specific timestamps
- Deaths at specific timestamps
- Cooldown usage clusters
- Benchmark comparison (pass in mock benchmark data)

Verify the scorer produces the correct top-N decision points with correct composite scores using the weights: health delta 40%, death proximity 30%, cooldown density 20%, benchmark deviation 10%.

- [ ] **Step 12: Run test, verify fails**
- [ ] **Step 13: Implement DecisionPointScorer**

Composite scoring algorithm from spec. Returns top 5-10 decision points sorted by score. Each point includes raid health snapshot, healer actions, and overlap/gap flags.

- [ ] **Step 14: Run test, verify passes**
- [ ] **Step 15: Commit**

```bash
git add backend/src/main/java/com/grovemind/analysis/DecisionPointScorer.java backend/src/test/
git commit -m "feat: implement decision point identification with composite scoring"
```

- [ ] **Step 16: Write test for BenchmarkComparator**

Given a team fight and benchmark analysis data, test that the comparator correctly identifies:
- Cooldown timing deviations > 5 seconds from benchmark
- Healing distribution differences
- Generates comparison data for heatmap ghost layers

- [ ] **Step 17: Run test, verify fails**
- [ ] **Step 18: Implement BenchmarkComparator**
- [ ] **Step 19: Run test, verify passes**
- [ ] **Step 20: Commit**

```bash
git add backend/src/main/java/com/grovemind/analysis/BenchmarkComparator.java backend/src/test/
git commit -m "feat: implement benchmark comparison for cooldown timing and healing distribution"
```

- [ ] **Step 21: Write test for PullTrendService**

`PullTrendService` compares overlap/gap events across pulls of the same boss on the same raid night. For each overlap or gap in the current pull, it checks whether the same pattern (same timestamp window ±5s, same healers/target) existed in previous pulls. Returns a trend: `improving` (was present before, now absent or less severe), `worsening` (was absent or less severe, now present), `stable` (unchanged), `new` (first pull).

Test: create 3 pulls with known overlaps/gaps. Verify trending for pull 3 correctly references pulls 1 and 2.

- [ ] **Step 22: Run test, verify fails**
- [ ] **Step 23: Implement PullTrendService**

Query `FightRepository.findByTeamIdAndBossNameAndRaidNightDate()` to get all pulls for the same boss. Load overlap/gap events for each. Compare current pull's events against prior pulls to assign trend values.

- [ ] **Step 24: Run test, verify passes**
- [ ] **Step 25: Commit**

```bash
git add backend/src/main/java/com/grovemind/analysis/PullTrendService.java backend/src/test/
git commit -m "feat: add pull-to-pull trend analysis for overlaps and gaps"
```

---

### Task 9: REST API Layer (Subagent D)

**Files:**
- Create: `backend/src/main/java/com/grovemind/config/CorsConfig.java`
- Create: `backend/src/main/java/com/grovemind/api/dto/TeamDto.java`
- Create: `backend/src/main/java/com/grovemind/api/dto/FightSummaryDto.java`
- Create: `backend/src/main/java/com/grovemind/api/dto/HeatmapDataDto.java`
- Create: `backend/src/main/java/com/grovemind/api/dto/DecisionPointDto.java`
- Create: `backend/src/main/java/com/grovemind/api/dto/GapOverlapReportDto.java`
- Create: `backend/src/main/java/com/grovemind/api/dto/ImportRequestDto.java`
- Create: `backend/src/main/java/com/grovemind/api/controller/TeamController.java`
- Create: `backend/src/main/java/com/grovemind/api/controller/FightController.java`
- Create: `backend/src/main/java/com/grovemind/api/controller/AnalysisController.java`
- Create: `backend/src/main/java/com/grovemind/api/controller/SyncController.java`

- [ ] **Step 1: Create CorsConfig**

Allow requests from `http://localhost:5173` (Vite dev server).

- [ ] **Step 2: Create DTO record classes**

Java records matching the TypeScript types defined in Task 5. Use records for immutability.

- [ ] **Step 3: Write controller test for TeamController**

```java
@WebMvcTest(TeamController.class)
class TeamControllerTest {
    @Autowired MockMvc mockMvc;
    @MockBean TeamRepository teamRepository;
    @MockBean HealerRepository healerRepository;

    @Test
    void getTeam_returnsTeamWithHealers() throws Exception {
        // setup mock data
        mockMvc.perform(get("/teams/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Symbiosis"))
            .andExpect(jsonPath("$.healers").isArray());
    }
}
```

- [ ] **Step 4: Run test, verify fails**
- [ ] **Step 5: Implement TeamController**

Endpoints:
- `GET /teams` — list teams
- `GET /teams/{id}` — team with healers
- `POST /teams` — create team
- `POST /teams/{id}/healers` — add healer to team

- [ ] **Step 6: Run test, verify passes**

- [ ] **Step 7: Implement FightController**

Endpoints:
- `GET /teams/{teamId}/fights?date={YYYY-MM-DD}` — fights for a raid night
- `GET /teams/{teamId}/fights?boss={bossName}` — all pulls on a boss
- `GET /fights/{fightId}` — fight details
- `POST /import` — trigger import of a WCL report (body: `{ reportCode, teamId }`)

- [ ] **Step 8: Implement AnalysisController**

Endpoints:
- `GET /fights/{fightId}/heatmap` — heatmap data for a fight
- `GET /fights/{fightId}/decision-points` — decision points for a fight
- `GET /fights/{fightId}/report` — gap & overlap report for a fight
- `GET /fights/{fightId}/heatmap?compareTo={otherFightId}` — pull comparison data

The analysis endpoints run the analysis engine on-demand if results aren't cached, then store and return results.

- [ ] **Step 9: Implement SyncController**

Endpoints:
- `POST /sync/trigger` — manually trigger a sync cycle
- `GET /sync/status` — last sync timestamp and status

- [ ] **Step 10: Commit**

```bash
git add backend/src/main/java/com/grovemind/api/ backend/src/main/java/com/grovemind/config/CorsConfig.java backend/src/test/
git commit -m "feat: add REST API controllers with DTOs for teams, fights, analysis, and sync"
```

---

## Wave 3: Frontend UI (Parallel)

Wave 3 has 3 independent subagents. They depend on Wave 1 (types) and Wave 2 (API layer).

### Task 10: App Shell & API Hooks (Shared Foundation)

**Files:**
- Create: `frontend/src/api/client.ts`
- Create: `frontend/src/api/useTeam.ts`
- Create: `frontend/src/api/useFights.ts`
- Create: `frontend/src/api/useHeatmapData.ts`
- Create: `frontend/src/api/useDecisionPoints.ts`
- Create: `frontend/src/api/useGapOverlapReport.ts`
- Create: `frontend/src/api/useSyncStatus.ts`
- Create: `frontend/src/components/layout/AppShell.tsx`
- Create: `frontend/src/components/layout/Sidebar.tsx`
- Create: `frontend/src/components/layout/Header.tsx`
- Modify: `frontend/src/App.tsx`

- [ ] **Step 1: Create API client with TanStack Query hooks**

```typescript
// src/api/client.ts
const BASE_URL = '/wow1/api';

export async function apiFetch<T>(path: string): Promise<T> {
  const response = await fetch(`${BASE_URL}${path}`);
  if (!response.ok) throw new Error(`API error: ${response.status}`);
  return response.json();
}
```

Each hook file wraps `useQuery` with the appropriate API call and cache key. Include `useSyncStatus` hook that calls `GET /sync/status` — returns `{ lastSyncedAt: string, status: string }` for the Header's "last synced" display.

- [ ] **Step 2: Create AppShell layout**

Nature-themed dark layout with sidebar navigation. Sidebar shows: team name, healer roster with class icons, raid night list. Header shows: current view breadcrumb, last synced timestamp, manual sync button.

- [ ] **Step 3: Set up React Router pages**

```tsx
// App.tsx
<Routes>
  <Route element={<AppShell />}>
    <Route path="/" element={<GrovePage />} />
    <Route path="/raids/:date" element={<RaidNightPage />} />
    <Route path="/raids/:date/:bossName" element={<BossPage />} />
    <Route path="/fights/:fightId" element={<FightAnalysisPage />} />
  </Route>
</Routes>
```

- [ ] **Step 4: Verify app renders with layout**

Run: `cd frontend && npm run dev`
Expected: App shows shell layout with sidebar and header at `localhost:5173/wow1/`.

- [ ] **Step 5: Commit**

```bash
git add frontend/src/
git commit -m "feat: add app shell layout, React Router pages, and TanStack Query API hooks"
```

---

### Task 11: Grove Home UI (Subagent E)

**Files:**
- Create: `frontend/src/components/grove/GroveCanvas.tsx`
- Create: `frontend/src/components/grove/HealerTree.tsx`
- Create: `frontend/src/components/grove/SynergyVine.tsx`
- Create: `frontend/src/pages/GrovePage.tsx`

- [ ] **Step 1: Create GrovePage with team overview**

Display team name, last raid date, and a summary of recent performance (total overlaps trending, total gaps trending). Links to recent raid nights.

- [ ] **Step 2: Create GroveCanvas with D3.js force layout**

Use D3 force simulation to position 5 healer tree nodes in a natural-looking arrangement. Each node is a `HealerTree` component. Edges between nodes are `SynergyVine` components.

- [ ] **Step 3: Create HealerTree component**

SVG tree icon themed per class (use distinct shapes/silhouettes + class colors from `colors.ts`). Shows healer name, spec, item level. Tree health (size, leaf density) driven by recent performance data.

- [ ] **Step 4: Create SynergyVine component**

SVG path connecting two healer nodes. Thickness = synergy strength (complement each other well). Color = green for good synergy, amber for overlap-heavy pairing. Animated with Framer Motion — vines grow on page load.

- [ ] **Step 5: Add raid night list below grove**

List of recent raid nights with boss kill counts, sorted newest first. Click navigates to `RaidNightPage`.

- [ ] **Step 6: Verify GrovePage renders**

Run: `cd frontend && npm run dev`
Expected: Grove visualization renders with placeholder/mock data.

- [ ] **Step 7: Commit**

```bash
git add frontend/src/components/grove/ frontend/src/pages/GrovePage.tsx
git commit -m "feat: add Grove home page with D3 force-layout healer tree visualization"
```

---

### Task 12: Heatmap + Decision Points UI (Subagent F)

**Files:**
- Create: `frontend/src/components/heatmap/PressureHeatmap.tsx`
- Create: `frontend/src/components/heatmap/HeatmapLane.tsx`
- Create: `frontend/src/components/heatmap/BossTimeline.tsx`
- Create: `frontend/src/components/heatmap/BenchmarkOverlay.tsx`
- Create: `frontend/src/components/heatmap/PullComparisonToggle.tsx`
- Create: `frontend/src/components/decision-points/DecisionPointList.tsx`
- Create: `frontend/src/components/decision-points/DecisionPointCard.tsx`
- Create: `frontend/src/components/decision-points/HeatmapZoom.tsx`
- Create: `frontend/src/pages/BossPage.tsx`
- Create: `frontend/src/pages/FightAnalysisPage.tsx`
- Create: `frontend/src/pages/RaidNightPage.tsx`

- [ ] **Step 1: Create RaidNightPage**

Shows all bosses attempted on that date. For each boss, show pull count, best attempt, kill status. Click navigates to `BossPage`.

- [ ] **Step 2: Create BossPage with pull list**

Shows all pulls for a boss on a raid night. Pull number, duration, wipe/kill, quick-glance overlap/gap counts. Toggle to compare two pulls side-by-side. Click a pull to navigate to `FightAnalysisPage`.

- [ ] **Step 3: Create PressureHeatmap component**

This is the core visualization. Built with D3.js:
- SVG with time (X axis) and stacked healer lanes (Y axis)
- Each `HeatmapLane` is a horizontal band showing healing pressure as a filled area chart
- Colors per healer from `colors.ts` with line patterns for accessibility
- Overlap zones (where 2+ healers are at high pressure simultaneously) highlighted with a red overlay
- Gap zones highlighted with a pulsing amber indicator
- X axis shows fight time in MM:SS format
- Hover tooltip: timestamp, healer name, healing pressure value, spells active

Use viridis-inspired colorblind-safe intensity scale within each lane.

- [ ] **Step 4: Create BossTimeline component**

Horizontal bar above the heatmap showing:
- Phase markers (P1, P2, P3) as vertical dividers with labels
- Major boss ability icons/markers at their timestamps
- Damage spikes as small red triangles

- [ ] **Step 5: Create BenchmarkOverlay component**

Semi-transparent ghost layer behind the heatmap lanes showing benchmark team average healing pressure. Toggle on/off. Helps user see "where should the pressure be distributed vs where it actually is."

- [ ] **Step 6: Create PullComparisonToggle**

When on BossPage with multiple pulls selected, renders two heatmaps side by side (or overlaid with opacity). Toggle between fight-start-aligned and phase-aligned modes.

- [ ] **Step 7: Create FightAnalysisPage**

Tab layout with three tabs:
1. **Heatmap** — `PressureHeatmap` + `BossTimeline` + `BenchmarkOverlay`
2. **Decision Points** — `DecisionPointList`
3. **Report** — `GapOverlapReport` (Task 13)

- [ ] **Step 8: Create DecisionPointList**

Vertical list of `DecisionPointCard` components, sorted by composite score (highest first). Shows count: "8 key moments identified."

- [ ] **Step 9: Create DecisionPointCard**

Expandable card showing:
- Timestamp badge + score badge
- One-line description ("Raid dropped to 32% — P2 transition")
- Healer actions as colored pills (one per healer who acted)
- Overlap/gap indicator icons
- "Persistent across pulls" badge if applicable
- Benchmark comparison: "Benchmark teams used X here instead"
- Expand to show `HeatmapZoom` — a 10-second window slice of the heatmap centered on this moment

- [ ] **Step 10: Create HeatmapZoom**

A mini version of `PressureHeatmap` showing only a 10-second window. Reuses the same D3 rendering with a narrower time domain.

- [ ] **Step 11: Verify heatmap renders with mock data**

Create a mock `HeatmapDataDto` with 5 healer lanes and render it. Verify lanes, boss timeline, and tooltips work.

- [ ] **Step 12: Write React Testing Library tests**

Test `PressureHeatmap`: renders correct number of healer lanes, applies class colors, shows boss phase markers. Test `DecisionPointCard`: renders description, healer action pills, expand/collapse behavior, persistent badge when applicable.

Run: `cd frontend && npm test`
Expected: PASS

- [ ] **Step 13: Commit**

```bash
git add frontend/src/components/heatmap/ frontend/src/components/decision-points/ frontend/src/pages/
git commit -m "feat: add healing pressure heatmap, boss timeline, decision point cards, and fight analysis page"
```

---

### Task 13: Gap & Overlap Report UI (Subagent G)

**Files:**
- Create: `frontend/src/components/report/GapOverlapReport.tsx`
- Create: `frontend/src/components/report/OverlapItem.tsx`
- Create: `frontend/src/components/report/GapItem.tsx`
- Create: `frontend/src/components/report/OpportunitiesPositives.tsx`

- [ ] **Step 1: Create GapOverlapReport container**

Two-column layout:
- Left: **Overlaps** section (ranked list)
- Right: **Gaps** section (ranked list)
- Bottom: **Opportunities & Positives** per healer

- [ ] **Step 2: Create OverlapItem component**

Card showing:
- Timestamp link (clicks scrolls to that point in heatmap)
- Description of the overlap
- Healer pills showing who was involved + which cooldowns
- "Wasted healing" number in red
- Pull trend indicator: arrow up (worsening), arrow down (improving), dash (stable), "NEW" badge

- [ ] **Step 3: Create GapItem component**

Card showing:
- Timestamp link
- Target player name + severity badge (colored: red for DEATH, orange for SUB_20, yellow for SUB_40)
- Description
- "Resulted in death" skull icon if applicable
- Pull trend indicator

- [ ] **Step 4: Create OpportunitiesPositives component**

Per-healer accordion. Each healer section shows:
- Healer name + class icon + spec
- **Positives** as green-tinted list items with checkmark icons
- **Opportunities** as amber-tinted list items with lightbulb icons

Growth-focused language throughout. No negativity.

- [ ] **Step 5: Integrate into FightAnalysisPage Report tab**

Wire up the `useGapOverlapReport` hook and pass data to `GapOverlapReport`. Handle loading and empty states.

- [ ] **Step 6: Add click-to-heatmap navigation**

When user clicks a timestamp link in an overlap or gap item, switch to the Heatmap tab and scroll/zoom to that moment.

- [ ] **Step 7: Verify report renders with mock data**

- [ ] **Step 8: Write React Testing Library tests**

Test `GapOverlapReport`: renders correct number of overlap and gap items, sorted by impact. Test `OverlapItem`: displays healer pills, wasted healing amount, trend arrow. Test `GapItem`: displays severity badge, death icon. Test `OpportunitiesPositives`: renders per-healer accordion with positives and opportunities.

Run: `cd frontend && npm test`
Expected: PASS

- [ ] **Step 9: Commit**

```bash
git add frontend/src/components/report/
git commit -m "feat: add gap/overlap report with trend indicators and opportunities/positives per healer"
```

---

## Task 14: End-to-End Integration & Polish

**Files:**
- Create: `frontend/cypress/e2e/fight-analysis.cy.ts`
- Modify: various files for bug fixes and polish

- [ ] **Step 1: Write full-stack integration test for import → analysis pipeline**

Using Testcontainers + WireMock: POST `/import` with a mock WCL report (including both healing and damage events) → verify fights, healing events, and damage events are stored → trigger analysis → verify overlap/gap events are computed → GET `/fights/{id}/heatmap` → verify heatmap data is returned → GET `/fights/{id}/report` → verify gap/overlap report is returned with trend data.

Run: `cd backend && ./mvnw test -Dtest=FullImportIntegrationTest`
Expected: PASS

- [ ] **Step 2: Write Cypress E2E test**

Test the full flow: navigate to grove → click raid night → click boss → click pull → verify heatmap renders → click decision point tab → verify cards render → click report tab → verify overlaps/gaps render.

Use `cy.intercept` to mock API responses.

- [ ] **Step 3: Run E2E test**

Run: `cd frontend && npx cypress run`
Expected: PASS

- [ ] **Step 4: Test full stack locally**

Start Docker Compose + backend + frontend. Import a real WCL report. Verify the full pipeline: import → analysis → heatmap → decision points → report.

- [ ] **Step 5: Fix any integration issues found**

- [ ] **Step 6: Add loading states and error boundaries**

Skeleton loaders for heatmap and report. Error boundaries with retry buttons. "No data yet — import a report to get started" empty state on grove page.

- [ ] **Step 7: Commit**

```bash
git add .
git commit -m "feat: add E2E tests, loading states, and integration polish"
```

---

## Subagent Dispatch Summary

| Wave | Subagent | Task(s) | Depends On |
|------|----------|---------|------------|
| 1 | Single agent | Tasks 1-5 (scaffolding, migrations, entities, repos, frontend scaffold) | None |
| 2 | Agent A | Task 6 (WCL integration) | Wave 1 |
| 2 | Agent B | Task 7 (Blizzard + Raider.io) | Wave 1 |
| 2 | Agent C | Task 8 (Analysis engine) | Wave 1 |
| 2 | Agent D | Task 9 (REST API layer) | Wave 1 |
| 3 | Shared | Task 10 (App shell + API hooks) | Wave 2 |
| 3 | Agent E | Task 11 (Grove UI) | Task 10 |
| 3 | Agent F | Task 12 (Heatmap + Decision Points) | Task 10 |
| 3 | Agent G | Task 13 (Report UI) | Task 10 |
| Final | Single | Task 14 (E2E integration) | All above |
