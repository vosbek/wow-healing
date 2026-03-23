package com.grovemind.domain.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "benchmark_fights")
public class BenchmarkFight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "criteria_id", nullable = false)
    private BenchmarkCriteria criteria;

    @Column(name = "wcl_report_code", nullable = false)
    private String wclReportCode;

    @Column(name = "wcl_fight_id", nullable = false)
    private Integer wclFightId;

    @Column(name = "boss_name", nullable = false)
    private String bossName;

    @Column(name = "duration_ms", nullable = false)
    private Long durationMs;

    @Column(name = "avg_ilvl", precision = 5, scale = 1)
    private BigDecimal avgIlvl;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "healer_comp", columnDefinition = "varchar[]", nullable = false)
    private List<String> healerComp;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "cooldown_timeline", columnDefinition = "jsonb", nullable = false)
    private String cooldownTimeline;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "healing_distribution", columnDefinition = "jsonb", nullable = false)
    private String healingDistribution;

    @Column(name = "fetched_at", nullable = false)
    private LocalDateTime fetchedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public BenchmarkCriteria getCriteria() { return criteria; }
    public void setCriteria(BenchmarkCriteria criteria) { this.criteria = criteria; }

    public String getWclReportCode() { return wclReportCode; }
    public void setWclReportCode(String wclReportCode) { this.wclReportCode = wclReportCode; }

    public Integer getWclFightId() { return wclFightId; }
    public void setWclFightId(Integer wclFightId) { this.wclFightId = wclFightId; }

    public String getBossName() { return bossName; }
    public void setBossName(String bossName) { this.bossName = bossName; }

    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }

    public BigDecimal getAvgIlvl() { return avgIlvl; }
    public void setAvgIlvl(BigDecimal avgIlvl) { this.avgIlvl = avgIlvl; }

    public List<String> getHealerComp() { return healerComp; }
    public void setHealerComp(List<String> healerComp) { this.healerComp = healerComp; }

    public String getCooldownTimeline() { return cooldownTimeline; }
    public void setCooldownTimeline(String cooldownTimeline) { this.cooldownTimeline = cooldownTimeline; }

    public String getHealingDistribution() { return healingDistribution; }
    public void setHealingDistribution(String healingDistribution) { this.healingDistribution = healingDistribution; }

    public LocalDateTime getFetchedAt() { return fetchedAt; }
    public void setFetchedAt(LocalDateTime fetchedAt) { this.fetchedAt = fetchedAt; }
}
