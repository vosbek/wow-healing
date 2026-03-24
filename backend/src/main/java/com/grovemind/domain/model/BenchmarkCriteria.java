package com.grovemind.domain.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "benchmark_criteria")
public class BenchmarkCriteria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(name = "boss_name", nullable = false)
    private String bossName;

    @Column(name = "difficulty", nullable = false)
    private String difficulty;

    @Column(name = "raid_size", nullable = false)
    private Integer raidSize;

    @Column(name = "ilvl_min", precision = 5, scale = 1)
    private BigDecimal ilvlMin;

    @Column(name = "ilvl_max", precision = 5, scale = 1)
    private BigDecimal ilvlMax;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "healer_classes", columnDefinition = "varchar[]", nullable = false)
    private List<String> healerClasses;

    @Column(name = "healer_count_min", nullable = false)
    private Integer healerCountMin;

    @Column(name = "healer_count_max", nullable = false)
    private Integer healerCountMax;

    @Column(name = "kill_time_min_ms")
    private Long killTimeMinMs;

    @Column(name = "kill_time_max_ms")
    private Long killTimeMaxMs;

    @Column(name = "patch_season")
    private String patchSeason;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Team getTeam() { return team; }
    public void setTeam(Team team) { this.team = team; }

    public String getBossName() { return bossName; }
    public void setBossName(String bossName) { this.bossName = bossName; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public Integer getRaidSize() { return raidSize; }
    public void setRaidSize(Integer raidSize) { this.raidSize = raidSize; }

    public BigDecimal getIlvlMin() { return ilvlMin; }
    public void setIlvlMin(BigDecimal ilvlMin) { this.ilvlMin = ilvlMin; }

    public BigDecimal getIlvlMax() { return ilvlMax; }
    public void setIlvlMax(BigDecimal ilvlMax) { this.ilvlMax = ilvlMax; }

    public List<String> getHealerClasses() { return healerClasses; }
    public void setHealerClasses(List<String> healerClasses) { this.healerClasses = healerClasses; }

    public Integer getHealerCountMin() { return healerCountMin; }
    public void setHealerCountMin(Integer healerCountMin) { this.healerCountMin = healerCountMin; }

    public Integer getHealerCountMax() { return healerCountMax; }
    public void setHealerCountMax(Integer healerCountMax) { this.healerCountMax = healerCountMax; }

    public Long getKillTimeMinMs() { return killTimeMinMs; }
    public void setKillTimeMinMs(Long killTimeMinMs) { this.killTimeMinMs = killTimeMinMs; }

    public Long getKillTimeMaxMs() { return killTimeMaxMs; }
    public void setKillTimeMaxMs(Long killTimeMaxMs) { this.killTimeMaxMs = killTimeMaxMs; }

    public String getPatchSeason() { return patchSeason; }
    public void setPatchSeason(String patchSeason) { this.patchSeason = patchSeason; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
