package com.grovemind.domain.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDateTime;

@Entity
@Table(name = "benchmark_analysis")
public class BenchmarkAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "criteria_id", nullable = false)
    private BenchmarkCriteria criteria;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "avg_cooldown_timeline", columnDefinition = "jsonb", nullable = false)
    private String avgCooldownTimeline;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "avg_healing_distribution", columnDefinition = "jsonb", nullable = false)
    private String avgHealingDistribution;

    @Column(name = "sample_size", nullable = false)
    private Integer sampleSize;

    @Column(name = "computed_at", nullable = false)
    private LocalDateTime computedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public BenchmarkCriteria getCriteria() { return criteria; }
    public void setCriteria(BenchmarkCriteria criteria) { this.criteria = criteria; }

    public String getAvgCooldownTimeline() { return avgCooldownTimeline; }
    public void setAvgCooldownTimeline(String avgCooldownTimeline) { this.avgCooldownTimeline = avgCooldownTimeline; }

    public String getAvgHealingDistribution() { return avgHealingDistribution; }
    public void setAvgHealingDistribution(String avgHealingDistribution) { this.avgHealingDistribution = avgHealingDistribution; }

    public Integer getSampleSize() { return sampleSize; }
    public void setSampleSize(Integer sampleSize) { this.sampleSize = sampleSize; }

    public LocalDateTime getComputedAt() { return computedAt; }
    public void setComputedAt(LocalDateTime computedAt) { this.computedAt = computedAt; }
}
