import { useLocation } from 'react-router-dom';
import { RefreshCw, Leaf } from 'lucide-react';
import { useSyncStatus, useTriggerSync } from '../../api/useSyncStatus';

function useBreadcrumb(): string {
  const { pathname } = useLocation();
  if (pathname === '/') return 'Grove Overview';
  const segments = pathname.split('/').filter(Boolean);
  if (segments[0] === 'raids' && segments.length === 1) return 'Raid Nights';
  if (segments[0] === 'raids' && segments.length === 2) return `Raid Night: ${segments[1]}`;
  if (segments[0] === 'raids' && segments.length === 3)
    return `${decodeURIComponent(segments[2])} - ${segments[1]}`;
  if (segments[0] === 'fights') return `Fight #${segments[1]}`;
  return 'Grove Mind';
}

function formatSyncTime(iso: string | null): string {
  if (!iso) return 'Never';
  const d = new Date(iso);
  return d.toLocaleString(undefined, {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export default function Header() {
  const breadcrumb = useBreadcrumb();
  const { data: syncStatus } = useSyncStatus();
  const triggerSync = useTriggerSync();
  const isSyncing = syncStatus?.status === 'RUNNING' || triggerSync.isPending;

  return (
    <header className="h-14 bg-stone-900 border-b border-stone-700 flex items-center justify-between px-6">
      <div className="flex items-center gap-2">
        <Leaf className="w-4 h-4 text-emerald-600" />
        <h1 className="text-stone-200 font-medium">{breadcrumb}</h1>
      </div>

      <div className="flex items-center gap-4 text-sm">
        <span className="text-stone-500">
          Synced: {formatSyncTime(syncStatus?.lastSyncedAt ?? null)}
        </span>
        <button
          onClick={() => triggerSync.mutate()}
          disabled={isSyncing}
          className="flex items-center gap-1.5 px-3 py-1.5 rounded bg-emerald-900/50 text-emerald-400 hover:bg-emerald-800/60 disabled:opacity-50 disabled:cursor-not-allowed transition-colors"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${isSyncing ? 'animate-spin' : ''}`} />
          {isSyncing ? 'Syncing...' : 'Sync'}
        </button>
      </div>
    </header>
  );
}
