import { Link } from 'react-router-dom';
import { TreePine } from 'lucide-react';
import { useTeams } from '../api/useTeam';
import GroveCanvas from '../components/grove/GroveCanvas';
import ErrorBoundary from '../components/ErrorBoundary';

const PLACEHOLDER_RAID_NIGHTS = [
  '2026-03-22',
  '2026-03-19',
  '2026-03-15',
  '2026-03-12',
  '2026-03-08',
];

export default function GrovePage() {
  const { data: teams, isLoading } = useTeams();
  const team = teams?.[0];

  if (isLoading) {
    return (
      <div className="flex items-center justify-center h-full">
        <p className="text-stone-400 text-lg">Loading grove...</p>
      </div>
    );
  }

  if (!team) {
    return (
      <div className="flex items-center justify-center h-full">
        <div className="text-center">
          <h1 className="text-3xl font-bold text-emerald-400">Grove Home</h1>
          <p className="mt-2 text-stone-400">
            No team found. Create a team to see your healing grove.
          </p>
        </div>
      </div>
    );
  }

  const hasHealerData = team.healers.length > 0;

  return (
    <div className="p-6 space-y-8">
      {/* Team header */}
      <div>
        <h1 className="text-3xl font-bold text-emerald-400">{team.name}</h1>
        <p className="mt-1 text-stone-400">
          {team.realm} &middot; {team.region.toUpperCase()}
        </p>
      </div>

      {/* Grove visualization */}
      <section className="bg-stone-900/50 rounded-xl border border-stone-800 p-4">
        <h2 className="text-lg font-semibold text-stone-300 mb-4">
          Healing Grove
        </h2>
        {hasHealerData ? (
          <ErrorBoundary>
            <GroveCanvas healers={team.healers} />
          </ErrorBoundary>
        ) : (
          <div className="flex flex-col items-center justify-center py-16 text-stone-500">
            <TreePine className="w-12 h-12 mb-3 opacity-40" />
            <p className="text-sm font-medium text-stone-400">
              No data yet — import a report to get started
            </p>
            <p className="text-xs text-stone-600 mt-1">
              Once you import a Warcraft Logs report, your healing grove will grow here.
            </p>
          </div>
        )}
      </section>

      {/* Recent Raid Nights */}
      <section className="bg-stone-900/50 rounded-xl border border-stone-800 p-4">
        <h2 className="text-lg font-semibold text-stone-300 mb-4">
          Recent Raid Nights
        </h2>
        <ul className="space-y-2">
          {PLACEHOLDER_RAID_NIGHTS.map((date) => (
            <li key={date}>
              <Link
                to={`/raids/${date}`}
                className="block px-4 py-3 rounded-lg bg-stone-900 border border-stone-800 hover:border-emerald-700 hover:bg-stone-800/70 transition-colors text-stone-300 hover:text-emerald-400"
              >
                {date}
              </Link>
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}
