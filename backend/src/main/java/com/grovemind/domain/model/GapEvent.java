package com.grovemind.domain.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "gap_events")
public class GapEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "fight_id", nullable = false)
    private Fight fight;

    @Column(name = "timestamp_ms", nullable = false)
    private Long timestampMs;

    @Column(name = "target_player", nullable = false)
    private String targetPlayer;

    @Column(name = "hp_percentage_low", precision = 5, scale = 2, nullable = false)
    private BigDecimal hpPercentageLow;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", columnDefinition = "gap_severity", nullable = false)
    private GapSeverity severity;

    @Column(name = "resulted_in_death", nullable = false)
    private Boolean resultedInDeath;

    @Column(name = "response_delay_ms")
    private Integer responseDelayMs;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Fight getFight() { return fight; }
    public void setFight(Fight fight) { this.fight = fight; }

    public Long getTimestampMs() { return timestampMs; }
    public void setTimestampMs(Long timestampMs) { this.timestampMs = timestampMs; }

    public String getTargetPlayer() { return targetPlayer; }
    public void setTargetPlayer(String targetPlayer) { this.targetPlayer = targetPlayer; }

    public BigDecimal getHpPercentageLow() { return hpPercentageLow; }
    public void setHpPercentageLow(BigDecimal hpPercentageLow) { this.hpPercentageLow = hpPercentageLow; }

    public GapSeverity getSeverity() { return severity; }
    public void setSeverity(GapSeverity severity) { this.severity = severity; }

    public Boolean getResultedInDeath() { return resultedInDeath; }
    public void setResultedInDeath(Boolean resultedInDeath) { this.resultedInDeath = resultedInDeath; }

    public Integer getResponseDelayMs() { return responseDelayMs; }
    public void setResponseDelayMs(Integer responseDelayMs) { this.responseDelayMs = responseDelayMs; }
}
