import { NavLink } from 'react-router-dom';
import { TreePine, Calendar, Users } from 'lucide-react';
import { useTeams } from '../../api/useTeam';
import { HEALER_COLORS, type HealerSpec } from '../../lib/colors';

export default function Sidebar() {
  const { data: teams } = useTeams();
  const team = teams?.[0];

  return (
    <aside className="w-64 bg-stone-900 border-r border-stone-700 flex flex-col h-full">
      {/* Logo / Title */}
      <div className="p-4 border-b border-stone-700">
        <NavLink to="/" className="flex items-center gap-2 text-emerald-400 hover:text-emerald-300 transition-colors">
          <TreePine className="w-6 h-6" />
          <span className="text-lg font-bold tracking-wide">Grove Mind</span>
        </NavLink>
      </div>

      {/* Team Info */}
      <div className="p-4 border-b border-stone-700">
        <div className="flex items-center gap-2 text-stone-400 text-xs uppercase tracking-wider mb-2">
          <Users className="w-3.5 h-3.5" />
          <span>Team</span>
        </div>
        {team ? (
          <>
            <p className="text-stone-200 font-medium">{team.name}</p>
            <p className="text-stone-500 text-sm">{team.realm} ({team.region.toUpperCase()})</p>
          </>
        ) : (
          <p className="text-stone-500 text-sm">Loading...</p>
        )}
      </div>

      {/* Healer Roster */}
      {team?.healers && team.healers.length > 0 && (
        <div className="p-4 border-b border-stone-700">
          <div className="text-stone-400 text-xs uppercase tracking-wider mb-2">Healers</div>
          <ul className="space-y-1.5">
            {team.healers.map((healer) => {
              const spec = `${healer.specName} ${healer.className}` as HealerSpec;
              const colorInfo = HEALER_COLORS[spec];
              return (
                <li key={healer.id} className="flex items-center gap-2 text-sm">
                  <span
                    className="w-2.5 h-2.5 rounded-full flex-shrink-0"
                    style={{ backgroundColor: colorInfo?.color ?? '#888' }}
                  />
                  <span className="text-stone-200">{healer.characterName}</span>
                  <span className="text-stone-500 text-xs ml-auto">
                    {colorInfo?.label ?? healer.specName}
                  </span>
                </li>
              );
            })}
          </ul>
        </div>
      )}

      {/* Navigation */}
      <nav className="flex-1 p-4 overflow-y-auto">
        <div className="text-stone-400 text-xs uppercase tracking-wider mb-2">
          <Calendar className="w-3.5 h-3.5 inline mr-1" />
          Raid Nights
        </div>
        <p className="text-stone-500 text-sm">Select a raid night from the Grove overview.</p>
      </nav>
    </aside>
  );
}
