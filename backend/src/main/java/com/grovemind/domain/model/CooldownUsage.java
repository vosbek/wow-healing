package com.grovemind.domain.model;

import jakarta.persistence.*;

@Entity
@Table(name = "cooldown_usage")
public class CooldownUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "fight_id", nullable = false)
    private Fight fight;

    @ManyToOne
    @JoinColumn(name = "healer_id", nullable = false)
    private Healer healer;

    @Column(name = "spell_id", nullable = false)
    private Integer spellId;

    @Column(name = "spell_name", nullable = false)
    private String spellName;

    @Column(name = "timestamp_ms", nullable = false)
    private Long timestampMs;

    @Column(name = "target_player")
    private String targetPlayer;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Fight getFight() { return fight; }
    public void setFight(Fight fight) { this.fight = fight; }

    public Healer getHealer() { return healer; }
    public void setHealer(Healer healer) { this.healer = healer; }

    public Integer getSpellId() { return spellId; }
    public void setSpellId(Integer spellId) { this.spellId = spellId; }

    public String getSpellName() { return spellName; }
    public void setSpellName(String spellName) { this.spellName = spellName; }

    public Long getTimestampMs() { return timestampMs; }
    public void setTimestampMs(Long timestampMs) { this.timestampMs = timestampMs; }

    public String getTargetPlayer() { return targetPlayer; }
    public void setTargetPlayer(String targetPlayer) { this.targetPlayer = targetPlayer; }
}
