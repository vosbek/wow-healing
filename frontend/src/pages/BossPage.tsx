import { useMemo } from 'react';
import { useParams, Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Skull, CheckCircle, Clock, ChevronRight, AlertCircle } from 'lucide-react';
import { useTeams } from '../api/useTeam';
import { useFightsByBoss } from '../api/useFights';

const formatDuration = (ms: number) => {
  const s = Math.floor(ms / 1000);
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
};

const STATUS_STYLES: Record<string, string> = {
  COMPLETE: 'text-emerald-400',
  PARTIAL: 'text-amber-400',
  PENDING: 'text-stone-500',
  FAILED: 'text-red-400',
};

export default function BossPage() {
  const { date, bossName } = useParams();
  const { data: teams, isLoading: teamsLoading } = useTeams();
  const teamId = teams?.[0]?.id ?? 0;
  const decodedBoss = bossName ? decodeURIComponent(bossName) : '';
  const { data: allFights, isLoading: fightsLoading } = useFightsByBoss(teamId, decodedBoss);

  const fights = useMemo(() => {
    if (!allFights || !date) return [];
    return [...allFights]
      .filter((f) => f.raidNightDate === date)
      .sort((a, b) => a.pullNumber - b.pullNumber);
  }, [allFights, date]);

  const isLoading = teamsLoading || fightsLoading;

  if (isLoading) {
    return (
      <div className="flex items-center justify-center h-full">
        <div className="text-stone-400 animate-pulse">Loading pulls...</div>
      </div>
    );
  }

  if (fights.length === 0) {
    return (
      <div className="flex items-center justify-center h-full">
        <div className="text-center">
          <h1 className="text-2xl font-bold text-stone-300">No pulls found</h1>
          <p className="mt-2 text-stone-500">
            No data for {decodedBoss} on {date}
          </p>
        </div>
      </div>
    );
  }

  return (
    <div className="max-w-4xl mx-auto px-4 py-6">
      <Link
        to={`/raids/${date}`}
        className="text-xs text-stone-500 hover:text-stone-300 transition-colors mb-4 inline-block"
      >
        &larr; Back to {date}
      </Link>
      <h1 className="text-2xl font-bold text-emerald-400 mb-1">{decodedBoss}</h1>
      <p className="text-stone-400 mb-6">
        {date} &middot; {fights.length} pull{fights.length !== 1 ? 's' : ''}
      </p>

      <div className="space-y-2">
        {fights.map((fight, i) => (
          <motion.div
            key={fight.id}
            initial={{ opacity: 0, y: 8 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: i * 0.03 }}
          >
            <Link
              to={`/fights/${fight.id}`}
              className="block rounded-lg border border-stone-700 bg-stone-900/60 hover:bg-stone-800/60 transition-colors px-4 py-3"
            >
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-3">
                  <span className="text-sm font-mono text-stone-500 w-8">
                    #{fight.pullNumber}
                  </span>
                  {fight.isKill ? (
                    <CheckCircle className="w-4 h-4 text-emerald-400" />
                  ) : (
                    <Skull className="w-4 h-4 text-red-400" />
                  )}
                  <span className="text-sm text-stone-200">
                    {fight.isKill ? 'Kill' : 'Wipe'}
                  </span>
                </div>

                <div className="flex items-center gap-4">
                  <div className="flex items-center gap-1.5 text-stone-400">
                    <Clock className="w-3.5 h-3.5" />
                    <span className="text-xs font-mono">
                      {formatDuration(fight.durationMs)}
                    </span>
                  </div>

                  {fight.importStatus !== 'COMPLETE' && (
                    <div
                      className={`flex items-center gap-1 text-xs ${STATUS_STYLES[fight.importStatus] ?? 'text-stone-500'}`}
                    >
                      <AlertCircle className="w-3 h-3" />
                      {fight.importStatus}
                    </div>
                  )}

                  <ChevronRight className="w-4 h-4 text-stone-500" />
                </div>
              </div>
            </Link>
          </motion.div>
        ))}
      </div>
    </div>
  );
}
