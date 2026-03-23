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

- Spring WebFlux for async external API calls
- Spring Scheduler for twice-weekly sync jobs (Tuesday & Friday)
- GraphQL client for Warcraft Logs API
- REST clients for Blizzard and Raider.io APIs
- PostgreSQL with Flyway migrations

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
| `healing_events` | Denormalized healing timeline per healer per fight |
| `cooldown_usage` | When each healer used each cooldown, with targets |
| `overlap_events` | Computed: 2+ healers hit the same target within a window |
| `gap_events` | Computed: player took heavy damage with no healer response |
| `healer_profiles` | Aggregated opportunity/positive stats over time |
| `plans` | Cooldown assignment plans (Phase 2) |
| `plan_diffs` | Plan vs reality comparisons (Phase 2) |
| `benchmark_criteria` | Saved benchmark search profiles |
| `benchmark_fights` | Cached public WCL fights matching criteria |
| `benchmark_analysis` | Aggregated cooldown/healing patterns from matched teams |

Healing events are denormalized at import time. Raw WCL data is deeply nested — we flatten into a timeline-friendly format for fast frontend rendering.

Parsed fight data is immutable once imported. Fetch from WCL once, parse, store, never re-fetch. Character data refreshes on the twice-weekly schedule.

## External API Integrations

| Integration | Protocol | Auth | Pull Schedule | Data |
|---|---|---|---|---|
| Warcraft Logs | GraphQL v2 | OAuth2 (Client ID: configured via env) | 2x/week + manual | Fight logs, healing events, public rankings |
| Blizzard | REST | OAuth2 (Client ID: configured via env) | 2x/week | Character profiles, talents, gear |
| Raider.io | REST | Public (no auth) | 2x/week | Team ratings, progression, comp meta |

Redirect URI for WCL OAuth: `http://localhost:5173/wow1/`

## Benchmarking System

When a boss is killed, the app queries WCL public rankings to find comparable kills:
- Similar ilvl range (±5)
- Similar healer comp archetype (same class mix, not exact characters)
- Similar kill time window

Aggregates those teams' cooldown timing and healing distribution into a baseline. Shown as a ghost layer on the heatmap and referenced in decision points.

Benchmark data is cached and refreshed on the twice-weekly schedule.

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

## Non-Goals (Phase 1)

- Real-time in-game overlay or addon
- M+ dungeon analysis (raid-focused first)
- Mobile app
- User authentication / multi-tenancy (single team initially)
