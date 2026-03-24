package com.grovemind.domain.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "fights")
public class Fight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(name = "wcl_report_code", nullable = false)
    private String wclReportCode;

    @Column(name = "wcl_fight_id", nullable = false)
    private Integer wclFightId;

    @Column(name = "boss_name", nullable = false)
    private String bossName;

    @Column(name = "boss_id")
    private Integer bossId;

    @Column(name = "difficulty")
    private String difficulty;

    @Column(name = "raid_size")
    private Integer raidSize;

    @Column(name = "duration_ms", nullable = false)
    private Long durationMs;

    @Column(name = "is_kill", nullable = false)
    private Boolean isKill;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "raid_night_date", nullable = false)
    private LocalDate raidNightDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "import_status", columnDefinition = "import_status", nullable = false)
    private ImportStatus importStatus;

    @Column(name = "avg_ilvl", precision = 5, scale = 1)
    private BigDecimal avgIlvl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "phase_timings", columnDefinition = "jsonb")
    private String phaseTimings;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Team getTeam() { return team; }
    public void setTeam(Team team) { this.team = team; }

    public String getWclReportCode() { return wclReportCode; }
    public void setWclReportCode(String wclReportCode) { this.wclReportCode = wclReportCode; }

    public Integer getWclFightId() { return wclFightId; }
    public void setWclFightId(Integer wclFightId) { this.wclFightId = wclFightId; }

    public String getBossName() { return bossName; }
    public void setBossName(String bossName) { this.bossName = bossName; }

    public Integer getBossId() { return bossId; }
    public void setBossId(Integer bossId) { this.bossId = bossId; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public Integer getRaidSize() { return raidSize; }
    public void setRaidSize(Integer raidSize) { this.raidSize = raidSize; }

    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }

    public Boolean getIsKill() { return isKill; }
    public void setIsKill(Boolean isKill) { this.isKill = isKill; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public LocalDate getRaidNightDate() { return raidNightDate; }
    public void setRaidNightDate(LocalDate raidNightDate) { this.raidNightDate = raidNightDate; }

    public ImportStatus getImportStatus() { return importStatus; }
    public void setImportStatus(ImportStatus importStatus) { this.importStatus = importStatus; }

    public BigDecimal getAvgIlvl() { return avgIlvl; }
    public void setAvgIlvl(BigDecimal avgIlvl) { this.avgIlvl = avgIlvl; }

    public String getPhaseTimings() { return phaseTimings; }
    public void setPhaseTimings(String phaseTimings) { this.phaseTimings = phaseTimings; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
