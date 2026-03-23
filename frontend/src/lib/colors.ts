export const HEALER_COLORS = {
  'Restoration Druid': { color: '#2ca02c', pattern: 'solid', label: 'Druid' },
  'Discipline Priest': { color: '#d4a017', pattern: 'dashed', label: 'Disc' },
  'Restoration Shaman': { color: '#1f77b4', pattern: 'dotted', label: 'Shaman' },
  'Holy Paladin': { color: '#e8e8e8', pattern: 'solid', label: 'Paladin' },
  'Preservation Evoker': { color: '#9467bd', pattern: 'dash-dot', label: 'Evoker' },
} as const;

export type HealerSpec = keyof typeof HEALER_COLORS;
