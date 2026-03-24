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
