import { useMemo } from 'react';
import { useParams, Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Skull, CheckCircle, Clock, ChevronRight } from 'lucide-react';
import { useTeams } from '../api/useTeam';
import { useFightsByDate } from '../api/useFights';
import type { FightSummaryDto } from '../types/api';

const formatDuration = (ms: number) => {
  const s = Math.floor(ms / 1000);
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
};

interface BossGroup {
  bossName: string;
  fights: FightSummaryDto[];
  pullCount: number;
  killed: boolean;
  bestAttempt: FightSummaryDto;
}

export default function RaidNightPage() {
  const { date } = useParams();
  const { data: teams, isLoading: teamsLoading } = useTeams();
  const teamId = teams?.[0]?.id ?? 0;
  const { data: fights, isLoading: fightsLoading } = useFightsByDate(teamId, date ?? '');

  const bossGroups = useMemo<BossGroup[]>(() => {
    if (!fights) return [];
    const map = new Map<string, FightSummaryDto[]>();
    for (const f of fights) {
      const list = map.get(f.bossName) ?? [];
      list.push(f);
      map.set(f.bossName, list);
    }
    return Array.from(map.entries()).map(([bossName, bossFights]) => {
      const killed = bossFights.some((f) => f.isKill);
      const bestAttempt =
        bossFights.find((f) => f.isKill) ??
        bossFights.reduce((a, b) => (a.durationMs > b.durationMs ? a : b));
      return {
        bossName,
        fights: bossFights,
        pullCount: bossFights.length,
        killed,
        bestAttempt,
      };
    });
  }, [fights]);

  const isLoading = teamsLoading || fightsLoading;

  if (isLoading) {
    return (
      <div className="flex items-center justify-center h-full">
        <div className="text-stone-400 animate-pulse">Loading raid night...</div>
      </div>
    );
  }

  if (!fights || fights.length === 0) {
    return (
      <div className="flex items-center justify-center h-full">
        <div className="text-center">
          <h1 className="text-2xl font-bold text-stone-300">No fights found</h1>
          <p className="mt-2 text-stone-500">No data for raid night {date}</p>
        </div>
      </div>
    );
  }

  return (
    <div className="max-w-4xl mx-auto px-4 py-6">
      <h1 className="text-2xl font-bold text-emerald-400 mb-1">Raid Night</h1>
      <p className="text-stone-400 mb-6">{date}</p>

      <div className="space-y-3">
        {bossGroups.map((group, i) => (
          <motion.div
            key={group.bossName}
            initial={{ opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: i * 0.05 }}
          >
            <Link
              to={`/raids/${date}/${encodeURIComponent(group.bossName)}`}
              className="block rounded-lg border border-stone-700 bg-stone-900/60 hover:bg-stone-800/60 transition-colors p-4"
            >
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-3">
                  {group.killed ? (
                    <CheckCircle className="w-5 h-5 text-emerald-400" />
                  ) : (
                    <Skull className="w-5 h-5 text-red-400" />
                  )}
                  <div>
                    <div className="text-lg font-semibold text-stone-200">
                      {group.bossName}
                    </div>
                    <div className="text-xs text-stone-500">
                      {group.pullCount} pull{group.pullCount !== 1 ? 's' : ''} &middot;{' '}
                      Best: {formatDuration(group.bestAttempt.durationMs)}
                      {group.killed && (
                        <span className="text-emerald-400 ml-1">(Kill)</span>
                      )}
                    </div>
                  </div>
                </div>
                <div className="flex items-center gap-2 text-stone-500">
                  <Clock className="w-4 h-4" />
                  <span className="text-xs">
                    {formatDuration(group.bestAttempt.durationMs)}
                  </span>
                  <ChevronRight className="w-4 h-4" />
                </div>
              </div>
            </Link>
          </motion.div>
        ))}
      </div>
    </div>
  );
}
