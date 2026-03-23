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
