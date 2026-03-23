package com.grovemind.domain.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.List;

@Entity
@Table(name = "overlap_events")
public class OverlapEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "fight_id", nullable = false)
    private Fight fight;

    @Column(name = "timestamp_ms", nullable = false)
    private Long timestampMs;

    @Column(name = "damage_event_description")
    private String damageEventDescription;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "healer_ids", columnDefinition = "bigint[]", nullable = false)
    private List<Long> healerIds;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "cooldowns_used", columnDefinition = "varchar[]", nullable = false)
    private List<String> cooldownsUsed;

    @Column(name = "wasted_healing", nullable = false)
    private Integer wastedHealing;

    @Column(name = "overheal_total", nullable = false)
    private Integer overhealTotal;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Fight getFight() { return fight; }
    public void setFight(Fight fight) { this.fight = fight; }

    public Long getTimestampMs() { return timestampMs; }
    public void setTimestampMs(Long timestampMs) { this.timestampMs = timestampMs; }

    public String getDamageEventDescription() { return damageEventDescription; }
    public void setDamageEventDescription(String damageEventDescription) { this.damageEventDescription = damageEventDescription; }

    public List<Long> getHealerIds() { return healerIds; }
    public void setHealerIds(List<Long> healerIds) { this.healerIds = healerIds; }

    public List<String> getCooldownsUsed() { return cooldownsUsed; }
    public void setCooldownsUsed(List<String> cooldownsUsed) { this.cooldownsUsed = cooldownsUsed; }

    public Integer getWastedHealing() { return wastedHealing; }
    public void setWastedHealing(Integer wastedHealing) { this.wastedHealing = wastedHealing; }

    public Integer getOverhealTotal() { return overhealTotal; }
    public void setOverhealTotal(Integer overhealTotal) { this.overhealTotal = overhealTotal; }
}
