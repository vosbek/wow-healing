import { useQuery } from '@tanstack/react-query';
import { apiFetch } from './client';
import type { FightSummaryDto } from '../types/api';

export function useFightsByDate(teamId: number, date: string) {
  return useQuery({
    queryKey: ['fights', teamId, 'date', date],
    queryFn: () => apiFetch<FightSummaryDto[]>(`/teams/${teamId}/fights?date=${date}`),
    enabled: !!teamId && !!date,
  });
}

export function useFightsByBoss(teamId: number, bossName: string) {
  return useQuery({
    queryKey: ['fights', teamId, 'boss', bossName],
    queryFn: () => apiFetch<FightSummaryDto[]>(`/teams/${teamId}/fights?boss=${encodeURIComponent(bossName)}`),
    enabled: !!teamId && !!bossName,
  });
}
