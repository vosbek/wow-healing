import { useQuery } from '@tanstack/react-query';
import { apiFetch } from './client';
import type { GapOverlapReportDto } from '../types/api';

export function useGapOverlapReport(fightId: number) {
  return useQuery({
    queryKey: ['gapOverlapReport', fightId],
    queryFn: () => apiFetch<GapOverlapReportDto>(`/fights/${fightId}/report`),
    enabled: !!fightId,
  });
}
