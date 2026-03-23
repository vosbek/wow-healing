package com.grovemind.domain.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "healers")
public class Healer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(name = "character_name", nullable = false)
    private String characterName;

    @Column(name = "realm")
    private String realm;

    @Column(name = "region")
    private String region;

    @Column(name = "class_name", nullable = false)
    private String className;

    @Column(name = "spec_name", nullable = false)
    private String specName;

    @Column(name = "item_level")
    private Integer itemLevel;

    @Column(name = "blizzard_character_id")
    private Long blizzardCharacterId;

    @Column(name = "raiderio_profile_url")
    private String raiderioProfileUrl;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Team getTeam() { return team; }
    public void setTeam(Team team) { this.team = team; }

    public String getCharacterName() { return characterName; }
    public void setCharacterName(String characterName) { this.characterName = characterName; }

    public String getRealm() { return realm; }
    public void setRealm(String realm) { this.realm = realm; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public String getSpecName() { return specName; }
    public void setSpecName(String specName) { this.specName = specName; }

    public Integer getItemLevel() { return itemLevel; }
    public void setItemLevel(Integer itemLevel) { this.itemLevel = itemLevel; }

    public Long getBlizzardCharacterId() { return blizzardCharacterId; }
    public void setBlizzardCharacterId(Long blizzardCharacterId) { this.blizzardCharacterId = blizzardCharacterId; }

    public String getRaiderioProfileUrl() { return raiderioProfileUrl; }
    public void setRaiderioProfileUrl(String raiderioProfileUrl) { this.raiderioProfileUrl = raiderioProfileUrl; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
