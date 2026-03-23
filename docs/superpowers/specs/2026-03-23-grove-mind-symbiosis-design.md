# Grove Mind Symbiosis Engine — Design Spec

## Overview

A cross-healer fusion analysis app for World of Warcraft raid teams. It ingests combat logs and character data, analyzes how a healer team's cooldowns and healing overlap or leave gaps, benchmarks against comparable teams, and presents actionable insights through a nature-themed UI.

**Target user:** Raid healing teams (4-5 healers) with a consistent roster who want to improve coordination through data, not guesswork.

**Reference healing core:** Disc Priest, Resto Druid, Resto Shaman, Holy Paladin, Preservation Evoker.

## Goals

1. Replace Visio + WoW Audit workflow with a purpose-built tool
2. Surface actionable overlap/gap data that Warcraftlogs doesn't show
3. Benchmark against teams with similar ilvl, comp, and progression — not just top parsers
4. Track improvement pull-to-pull within a raid night, not just week-over-week
5. Serve as a portfolio piece demonstrating full-stack skills with innovative UI
6. Build a real user base in the WoW healing community

## Architecture

```
┌─────────────────────────────────────────────────┐
│              Grove Mind UI (React)               │
│  Heatmap, Decision Points, Reports, Grove viz    │
├─────────────────────────────────────────────────┤
│          Symbiosis Engine (Java/Spring)           │
│  Analysis, pattern detection, plan generation    │
├─────────────────────────────────────────────────┤
│            Data Layer (PostgreSQL)                │
│  Fight logs, healer profiles, team history       │
└─────────────────────────────────────────────────┘
        ↕                ↕               ↕
  Warcraft Logs API  Blizzard API   Raider.io API
```

### Backend — Java 21 + Spring Boot 3

- Spring MVC controllers for the REST API layer
- Spring `WebClient` for async external API calls (WCL, Blizzard, Raider.io) — no full WebFlux stack
- Spring Scheduler for twice-weekly sync jobs (Tuesday & Friday)
- GraphQL client (Spring GraphQL + WebClient) for Warcraft Logs API
- REST clients (WebClient) for Blizzard and Raider.io APIs
- PostgreSQL with Spring Data JPA + Flyway migrations

### Frontend — React + TypeScript

- D3.js for heatmap and grove visualizations
- Tailwind CSS + shadcn/ui for layout and components
- Framer Motion for grove animations
- TanStack Query for data fetching/caching
- Vite for build tooling

### Database — PostgreSQL

Core tables:

| Table | Purpose |
|---|---|
| `teams` | Raid team(s) |
| `healers` | Roster members linked to Blizzard character data |
| `fights` | Parsed fight records (boss, duration, kill/wipe, phase timings) |
| `healing_events` | Denormalized healing timeline per healer per fight (see schema below) |
| `cooldown_usage` | When each healer used each cooldown, with targets |
| `damage_events` | Boss and environmental damage events with player HP tracking |
| `overlap_events` | Computed: 2+ healers hit the same target within a window |
| `gap_events` | Computed: player took heavy damage with no healer response |
| `healer_profiles` | Aggregated opportunity/positive stats over time |
| `plans` | Cooldown assignment plans (Phase 2) |
| `plan_diffs` | Plan vs reality comparisons (Phase 2) |
| `benchmark_criteria` | Saved benchmark search profiles |
| `benchmark_fights` | Cached public WCL fights matching criteria |
| `benchmark_analysis` | Aggregated cooldown/healing patterns from matched teams |

**`healing_events` schema:**

| Column | Type | Description |
|---|---|---|
| `id` | bigint | Primary key |
| `fight_id` | FK → fights | Which fight this event belongs to |
| `healer_id` | FK → healers | Source healer |
| `target_player` | varchar | Target player name |
| `spell_id` | int | WoW spell ID |
| `spell_name` | varchar | Spell name for display |
| `event_type` | enum | `direct_heal`, `hot_application`, `hot_tick`, `absorb_apply`, `absorb_consume` |
| `timestamp_ms` | bigint | Milliseconds from fight start |
| `amount` | int | Effective healing done |
| `overheal` | int | Overhealing amount |
| `is_cooldown` | boolean | Whether this is a major raid cooldown (Tranq, Barrier, SLT, etc.) |

One row per heal event (including individual HoT ticks). Absorbs are tracked as `absorb_apply` (shield placed) and `absorb_consume` (damage absorbed), allowing Disc Priest shields to be treated correctly in overlap detection.

Healing events are denormalized at import time. Raw WCL data is deeply nested — we flatten into this timeline-friendly format for fast frontend rendering.

Parsed fight data is immutable once imported. Fetch from WCL once, parse, store, never re-fetch. Character data refreshes on the twice-weekly schedule.

**Data volume estimates:** A typical mythic raid night produces ~10-20 pulls per boss, ~3 bosses progressed, with ~5,000-15,000 healing events per pull across 5 healers. That's roughly 150k-900k rows per raid night. Retention policy: keep all data for the current tier (4-6 months). Older tiers archived to cold storage or pruned on user request.

## Overlap & Gap Detection Algorithms

### Overlap Detection

An **overlap** occurs when 2+ healers use major cooldowns or burst healing on the same damage event within a configurable window (default: 3 seconds). The algorithm:

1. Identify damage events where total raid damage exceeds 30% of raid max HP within a 3-second window
2. For each damage event, collect all major healer cooldowns and burst healing cast within a window of [-2s, +5s] relative to the damage peak
3. If 2+ healers responded with major cooldowns, flag as overlap
4. Score the overlap by estimating how much healing was wasted (overheal generated by the redundant cooldown)

Absorbs (Disc Priest barriers, Power Word: Shield) are counted as healing responses. An absorb that was applied *before* the damage event and consumed *during* it counts as a response — not just heals cast after the damage.

### Gap Detection

A **gap** occurs when a player takes significant damage and receives no meaningful healing response. The algorithm:

1. Identify moments where any player drops below 40% HP
2. Check if any healer cast a direct heal or applied a HoT to that target within the next 3 seconds
3. Passive HoT ticks already rolling count as coverage — the gap is about *intentional* response, not incidental ticks
4. If no healer responded, flag as a gap. Score by severity: deaths > sub-20% HP > sub-40% HP

### Decision Point Identification

A **decision point** is a moment where healer choices had high impact. The system identifies them by scoring moments on a composite of:

1. **Raid health delta** — moments where raid HP swung by >25% within 5 seconds (weight: 40%)
2. **Death proximity** — moments within 5 seconds before a player death (weight: 30%)
3. **Cooldown density** — moments where 2+ major cooldowns were used within 5 seconds (weight: 20%)
4. **Deviation from benchmark** — moments where the team's cooldown timing diverged from the benchmark baseline by >5 seconds (weight: 10%)

Top 5-10 moments by composite score are surfaced as decision points.

## External API Integrations

| Integration | Protocol | Auth | Pull Schedule | Data |
|---|---|---|---|---|
| Warcraft Logs | GraphQL v2 | OAuth2 (Client ID: configured via env) | 2x/week + manual | Fight logs, healing events, public rankings |
| Blizzard | REST | OAuth2 (Client ID: configured via env) | 2x/week | Character profiles, talents, gear |
| Raider.io | REST | Public (no auth) | 2x/week | Team ratings, progression, comp meta |

Redirect URI for WCL OAuth: `http://localhost:5173/wow1/`

## Benchmarking System

When a boss is killed, the app queries WCL public rankings to find comparable kills:
- Same difficulty (Mythic, Heroic, or Normal — matched exactly)
- Same raid size (20 for Mythic, ±2 for flex difficulties)
- Similar ilvl range (±5)
- Similar healer comp archetype: at least 3 of 5 healer classes matching, same total healer count (±1)
- Similar kill time window (±15%)
- Same patch/season — only compare kills from the current raid tier

Aggregates those teams' cooldown timing and healing distribution into a baseline. Shown as a ghost layer on the heatmap and referenced in decision points.

Benchmark data is cached and refreshed on the twice-weekly schedule. Once a benchmark fight is fetched and parsed, the parsed data is immutable (same as team fight data). The refresh cycle fetches *new* public kills that match criteria — it does not re-fetch or re-parse previously cached fights. Benchmark baselines are computed from all cached fights and may shift as new data is added, but previously analyzed team fights retain their original verdicts.

## UI Views

### 1. Team Grove (Home)

The healer team visualized as an interconnected grove of trees. Each healer is a tree themed to their class. Connecting vines represent synergy — thick healthy vines for complementary healing, withered vines for wasteful overlap. Grove health reflects recent performance trends. Entry point to all other views.

### 2. Healing Pressure Heatmap

Primary fight analysis view. Time on X axis, healing pressure intensity on Y. Color-coded bands per healer stacked to show who's carrying the load at each moment:
- Handoff points between healers
- Pile-ups where everyone panics at once
- Solo-healing stretches
- Boss phase markers and damage events overlaid

Benchmark baseline shown as a subtle outline. Supports pull-to-pull comparison — side-by-side or overlaid heatmaps across attempts on the same boss within a raid night.

### 3. Decision Points

A curated feed of the 5-10 moments that mattered most in a fight. Each decision point is a card showing:
- What happened (raid dropped to 35%)
- What each healer did
- The overlap/gap verdict
- What benchmark teams did at the same moment
- Expandable to show heatmap zoomed into that 10-second window

Tracks which decision points are persistent across pulls (planning problem) vs one-off (reaction problem).

### 4. Gap & Overlap Report

The "just tell me what to fix" view:
- **Top overlaps** — ranked by wasted healing impact with pull-to-pull trending
- **Top gaps** — ranked by danger, linked to deaths
- Each item links to the relevant decision point and heatmap moment
- **Opportunities & Positives** section per healer — growth-focused, not critical

### 5. Planner (Phase 2)

Drag-and-drop cooldown assignment board. Import boss timeline, slot in cooldowns. After the fight, overlay reality vs plan as a visual diff. Suggestions informed by gap/overlap data and benchmark patterns.

## User Flow

```
Grove (overview)
  → Pick a raid night
    → Pick a boss
      → See all pulls
        → Heatmap (per pull or overlaid for comparison)
        → Decision Points (persistent vs one-off across pulls)
        → Gap/Overlap Report (trending across pulls)
        → Planner (adjust between pulls) [Phase 2]
```

## Development Phases

### Phase 1 — Symbiosis Analyzer
Retrospective log analysis. Import fights, view heatmap, decision points, and gap/overlap report. Benchmark comparison. Pull-to-pull tracking.

### Phase 2 — Symbiosis Planner
Drag-and-drop cooldown planning. Plan vs reality diff. Suggestions based on analysis data.

### Phase 3 — Grove Mind Intelligence
Pattern learning across weeks. Healer personality profiles evolving over time. Living grove visualization that grows with team improvement. AI-driven recommendations.

## Subagent Architecture

Three waves of parallel development:

**Wave 1:** Data Foundation — DB schema, Flyway migrations, domain models, repository layer

**Wave 2 (parallel):**
- WCL Integration — GraphQL client, log parser, healing event denormalization
- Blizzard + Raider.io Integration — REST clients, character/team data sync, scheduled pulls
- Analysis Engine — Overlap detection, gap detection, decision point identification, benchmark comparison
- REST API Layer — Spring controllers, DTOs, API contracts

**Wave 3 (parallel):**
- Grove Home UI — Team grove visualization, D3 tree rendering, animations
- Heatmap + Decision Points UI — Pressure heatmap, decision point cards, pull comparison
- Gap/Overlap Report UI — Ranked report view, opportunities & positives

## Boss Phase & Ability Timelines

Boss phase markers and ability timelines are derived from WCL fight data:
- Phase transitions detected from boss health percentage thresholds (e.g., P2 at 70% HP) or specific ability cast events logged by WCL
- Major boss abilities (raid-wide damage events) extracted from the WCL damage-taken events filtered by boss as source
- Phase timing data is stored per fight since push timings vary between pulls

## Pull-to-Pull Comparison Alignment

When comparing heatmaps across pulls of the same boss:
- **Default alignment: fight start** — all pulls aligned at 0:00 (pull timer)
- **Phase-aligned mode** — pulls aligned by phase transition timestamps so P2 lines up with P2 regardless of push timing
- Toggle between modes in the UI. Phase-aligned is more useful for analyzing specific phase problems; time-aligned is better for overall pacing comparison.

## API Resilience & Rate Limits

**WCL GraphQL API:**
- Rate limited by "points" per hour based on query complexity
- Estimated cost: ~10-20 points per fight import (healing events query), ~5 points per benchmark search page
- Budget: batch imports to stay under 80% of hourly limit. If limit approached, queue remaining work for next hour
- Benchmark queries throttled separately: max 50 benchmark fights fetched per sync cycle

**Blizzard API:**
- Rate limited per hour. Character data queries are lightweight — well within limits for a 20-person roster
- Token refresh handled automatically via OAuth2 client credentials flow

**Raider.io API:**
- Public, no auth. Rate limits are generous. Standard backoff on 429 responses.

**Failure handling:**
- Partial import failure: mark fight as `import_status = PARTIAL`, surface in UI, allow re-import
- Full API outage: skip sync cycle, log warning, retry on next scheduled run
- UI shows a "last synced" timestamp so users know data freshness

## Security

- API client IDs and secrets stored in environment variables (`.env` file, gitignored)
- OAuth2 tokens stored in the database, encrypted at rest
- No user-facing auth in Phase 1 (single-team local app)
- Phase 2+ will add user authentication if the app goes multi-tenant

## Testing Strategy

- **Analysis engine:** Unit tests with fixtures from real (anonymized) WCL data. Golden-file tests for overlap/gap detection and decision point scoring
- **API clients:** Integration tests against recorded responses (WireMock for REST, recorded GraphQL responses for WCL)
- **Frontend:** React Testing Library for component behavior. Storybook for visual component development. Cypress for end-to-end flows
- **Database:** Testcontainers with PostgreSQL for repository layer tests

## Deployment (Phase 1)

- Local development: Docker Compose with PostgreSQL container + Spring Boot app + Vite dev server
- Single `docker-compose.yml` at project root
- No cloud deployment in Phase 1 — runs on the user's machine

## Subagent Wave 1 Scope Note

Wave 1 creates the full database schema including Phase 2 tables (`plans`, `plan_diffs`). This is intentional — Flyway migrations are easier to manage when the schema evolves incrementally. However, Wave 1 only creates domain models and repository interfaces for Phase 1 tables. Phase 2 domain code is deferred.

## Frontend Routing

The app runs under the `/wow1/` path prefix (matching the WCL OAuth redirect URI). React Router configured with `basename="/wow1/"`. Spring Boot API served under `/wow1/api/`.

## Accessibility

Heatmap color palettes use a colorblind-friendly scheme (viridis or similar perceptually uniform palette). All color-coded elements include a secondary visual indicator (pattern, icon, or label) so information is not conveyed by color alone.

## Non-Goals (Phase 1)

- Real-time in-game overlay or addon
- M+ dungeon analysis (raid-focused first)
- Mobile app
- User authentication / multi-tenancy (single team initially)
