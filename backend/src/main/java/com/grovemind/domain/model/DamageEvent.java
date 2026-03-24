package com.grovemind.domain.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "damage_events")
public class DamageEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "fight_id", nullable = false)
    private Fight fight;

    @Column(name = "target_player", nullable = false)
    private String targetPlayer;

    @Column(name = "source_name", nullable = false)
    private String sourceName;

    @Column(name = "source_is_boss", nullable = false)
    private Boolean sourceIsBoss;

    @Column(name = "spell_id", nullable = false)
    private Integer spellId;

    @Column(name = "spell_name", nullable = false)
    private String spellName;

    @Column(name = "timestamp_ms", nullable = false)
    private Long timestampMs;

    @Column(name = "amount", nullable = false)
    private Integer amount;

    @Column(name = "overkill", nullable = false)
    private Integer overkill;

    @Column(name = "hp_remaining_pct", precision = 5, scale = 2)
    private BigDecimal hpRemainingPct;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Fight getFight() { return fight; }
    public void setFight(Fight fight) { this.fight = fight; }

    public String getTargetPlayer() { return targetPlayer; }
    public void setTargetPlayer(String targetPlayer) { this.targetPlayer = targetPlayer; }

    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }

    public Boolean getSourceIsBoss() { return sourceIsBoss; }
    public void setSourceIsBoss(Boolean sourceIsBoss) { this.sourceIsBoss = sourceIsBoss; }

    public Integer getSpellId() { return spellId; }
    public void setSpellId(Integer spellId) { this.spellId = spellId; }

    public String getSpellName() { return spellName; }
    public void setSpellName(String spellName) { this.spellName = spellName; }

    public Long getTimestampMs() { return timestampMs; }
    public void setTimestampMs(Long timestampMs) { this.timestampMs = timestampMs; }

    public Integer getAmount() { return amount; }
    public void setAmount(Integer amount) { this.amount = amount; }

    public Integer getOverkill() { return overkill; }
    public void setOverkill(Integer overkill) { this.overkill = overkill; }

    public BigDecimal getHpRemainingPct() { return hpRemainingPct; }
    public void setHpRemainingPct(BigDecimal hpRemainingPct) { this.hpRemainingPct = hpRemainingPct; }
}
