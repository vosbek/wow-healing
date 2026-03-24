package com.grovemind.domain.model;

import jakarta.persistence.*;

@Entity
@Table(name = "healing_events")
public class HealingEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "fight_id", nullable = false)
    private Fight fight;

    @ManyToOne
    @JoinColumn(name = "healer_id", nullable = false)
    private Healer healer;

    @Column(name = "target_player", nullable = false)
    private String targetPlayer;

    @Column(name = "spell_id", nullable = false)
    private Integer spellId;

    @Column(name = "spell_name", nullable = false)
    private String spellName;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", columnDefinition = "event_type", nullable = false)
    private EventType eventType;

    @Column(name = "timestamp_ms", nullable = false)
    private Long timestampMs;

    @Column(name = "amount", nullable = false)
    private Integer amount;

    @Column(name = "overheal", nullable = false)
    private Integer overheal;

    @Column(name = "is_cooldown", nullable = false)
    private Boolean isCooldown;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Fight getFight() { return fight; }
    public void setFight(Fight fight) { this.fight = fight; }

    public Healer getHealer() { return healer; }
    public void setHealer(Healer healer) { this.healer = healer; }

    public String getTargetPlayer() { return targetPlayer; }
    public void setTargetPlayer(String targetPlayer) { this.targetPlayer = targetPlayer; }

    public Integer getSpellId() { return spellId; }
    public void setSpellId(Integer spellId) { this.spellId = spellId; }

    public String getSpellName() { return spellName; }
    public void setSpellName(String spellName) { this.spellName = spellName; }

    public EventType getEventType() { return eventType; }
    public void setEventType(EventType eventType) { this.eventType = eventType; }

    public Long getTimestampMs() { return timestampMs; }
    public void setTimestampMs(Long timestampMs) { this.timestampMs = timestampMs; }

    public Integer getAmount() { return amount; }
    public void setAmount(Integer amount) { this.amount = amount; }

    public Integer getOverheal() { return overheal; }
    public void setOverheal(Integer overheal) { this.overheal = overheal; }

    public Boolean getIsCooldown() { return isCooldown; }
    public void setIsCooldown(Boolean isCooldown) { this.isCooldown = isCooldown; }
}
