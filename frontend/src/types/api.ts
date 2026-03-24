export interface TeamDto {
  id: number;
  name: string;
  realm: string;
  region: string;
  healers: HealerDto[];
}

export interface HealerDto {
  id: number;
  characterName: string;
  className: string;
  specName: string;
  itemLevel: number;
}

export interface FightSummaryDto {
  id: number;
  bossName: string;
  difficulty: string;
  durationMs: number;
  isKill: boolean;
  startTime: string;
  raidNightDate: string;
  importStatus: 'PENDING' | 'COMPLETE' | 'PARTIAL' | 'FAILED';
  pullNumber: number;
}

export interface HeatmapDataDto {
  fightId: number;
  durationMs: number;
  lanes: HeatmapLaneDto[];
  bossEvents: BossEventDto[];
  phaseMarkers: PhaseMarkerDto[];
  benchmarkBaseline?: HeatmapLaneDto[];
}

export interface HeatmapLaneDto {
  healerId: number;
  healerName: string;
  specName: string;
  dataPoints: HeatmapPointDto[];
}

export interface HeatmapPointDto {
  timestampMs: number;
  healingPressure: number;
  isOverlap: boolean;
  isGap: boolean;
}

export interface BossEventDto {
  timestampMs: number;
  description: string;
  damageAmount: number;
}

export interface PhaseMarkerDto {
  timestampMs: number;
  phaseName: string;
}

export interface DecisionPointDto {
  id: number;
  timestampMs: number;
  compositeScore: number;
  raidHealthDelta: number;
  description: string;
  healerActions: HealerActionDto[];
  benchmarkActions?: HealerActionDto[];
  overlapDetected: boolean;
  gapDetected: boolean;
  persistentAcrossPulls: boolean;
}

export interface HealerActionDto {
  healerName: string;
  specName: string;
  action: string;
  spellName: string;
}

export interface GapOverlapReportDto {
  fightId: number;
  overlaps: OverlapItemDto[];
  gaps: GapItemDto[];
  healerOpportunities: HealerOpportunitiesDto[];
}

export interface OverlapItemDto {
  timestampMs: number;
  description: string;
  healersInvolved: string[];
  cooldownsUsed: string[];
  wastedHealing: number;
  pullTrend: 'improving' | 'worsening' | 'stable' | 'new';
}

export interface GapItemDto {
  timestampMs: number;
  targetPlayer: string;
  severity: 'DEATH' | 'SUB_20' | 'SUB_40';
  resultedInDeath: boolean;
  description: string;
  pullTrend: 'improving' | 'worsening' | 'stable' | 'new';
}

export interface HealerOpportunitiesDto {
  healerName: string;
  specName: string;
  positives: string[];
  opportunities: string[];
}

export interface SyncStatusDto {
  lastSyncedAt: string | null;
  status: string;
}
