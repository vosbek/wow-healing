import { useQuery } from '@tanstack/react-query';
import { apiFetch } from './client';
import type { TeamDto } from '../types/api';

export function useTeams() {
  return useQuery({
    queryKey: ['teams'],
    queryFn: () => apiFetch<TeamDto[]>('/teams'),
  });
}

export function useTeam(teamId: number) {
  return useQuery({
    queryKey: ['teams', teamId],
    queryFn: () => apiFetch<TeamDto>(`/teams/${teamId}`),
    enabled: !!teamId,
  });
}
