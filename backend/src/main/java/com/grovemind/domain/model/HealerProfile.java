package com.grovemind.domain.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "healer_profiles")
public class HealerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "healer_id", nullable = false)
    private Healer healer;

    @ManyToOne
    @JoinColumn(name = "fight_id", nullable = false)
    private Fight fight;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "positives", columnDefinition = "jsonb", nullable = false)
    private String positives;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "opportunities", columnDefinition = "jsonb", nullable = false)
    private String opportunities;

    @Column(name = "overlap_count", nullable = false)
    private Integer overlapCount;

    @Column(name = "gap_count", nullable = false)
    private Integer gapCount;

    @Column(name = "cooldown_efficiency_pct", precision = 5, scale = 2)
    private BigDecimal cooldownEfficiencyPct;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Healer getHealer() { return healer; }
    public void setHealer(Healer healer) { this.healer = healer; }

    public Fight getFight() { return fight; }
    public void setFight(Fight fight) { this.fight = fight; }

    public String getPositives() { return positives; }
    public void setPositives(String positives) { this.positives = positives; }

    public String getOpportunities() { return opportunities; }
    public void setOpportunities(String opportunities) { this.opportunities = opportunities; }

    public Integer getOverlapCount() { return overlapCount; }
    public void setOverlapCount(Integer overlapCount) { this.overlapCount = overlapCount; }

    public Integer getGapCount() { return gapCount; }
    public void setGapCount(Integer gapCount) { this.gapCount = gapCount; }

    public BigDecimal getCooldownEfficiencyPct() { return cooldownEfficiencyPct; }
    public void setCooldownEfficiencyPct(BigDecimal cooldownEfficiencyPct) { this.cooldownEfficiencyPct = cooldownEfficiencyPct; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
