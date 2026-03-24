import { useQuery } from '@tanstack/react-query';
import { apiFetch } from './client';
import type { HeatmapDataDto } from '../types/api';

export function useHeatmapData(fightId: number) {
  return useQuery({
    queryKey: ['heatmap', fightId],
    queryFn: () => apiFetch<HeatmapDataDto>(`/fights/${fightId}/heatmap`),
    enabled: !!fightId,
  });
}
