import { useQuery } from '@tanstack/react-query';
import { apiFetch } from './client';
import type { DecisionPointDto } from '../types/api';

export function useDecisionPoints(fightId: number) {
  return useQuery({
    queryKey: ['decisionPoints', fightId],
    queryFn: () => apiFetch<DecisionPointDto[]>(`/fights/${fightId}/decision-points`),
    enabled: !!fightId,
  });
}
