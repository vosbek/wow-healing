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
