import { memo } from 'react';
import { Skull } from 'lucide-react';
import type { GapItemDto } from '../../types/api';
import { formatTime } from '../../lib/formatTime';
import TrendIndicator from './TrendIndicator';

interface GapItemProps {
  gap: GapItemDto;
  onTimestampClick?: (ms: number) => void;
}

const SEVERITY_STYLES: Record<GapItemDto['severity'], string> = {
  DEATH: 'bg-red-500/20 text-red-400 border-red-500/30',
  SUB_20: 'bg-orange-500/20 text-orange-400 border-orange-500/30',
  SUB_40: 'bg-yellow-500/20 text-yellow-400 border-yellow-500/30',
};

const SEVERITY_LABELS: Record<GapItemDto['severity'], string> = {
  DEATH: 'Death',
  SUB_20: '< 20% HP',
  SUB_40: '< 40% HP',
};

export default memo(function GapItem({ gap, onTimestampClick }: GapItemProps) {
  return (
    <div className="rounded-lg bg-stone-900 border border-stone-800 p-3 space-y-2">
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => onTimestampClick?.(gap.timestampMs)}
            aria-label={`Jump to ${formatTime(gap.timestampMs)}`}
            className="font-mono text-xs px-2 py-0.5 rounded bg-stone-800 text-emerald-400 hover:bg-stone-700 transition-colors cursor-pointer"
          >
            {formatTime(gap.timestampMs)}
          </button>
          <span
            className={`text-xs px-2 py-0.5 rounded border ${SEVERITY_STYLES[gap.severity]}`}
          >
            {SEVERITY_LABELS[gap.severity]}
          </span>
          {gap.resultedInDeath && (
            <Skull className="w-4 h-4 text-red-400" aria-label="Resulted in death" role="img" />
          )}
        </div>
        <TrendIndicator trend={gap.pullTrend} />
      </div>

      <div className="text-sm text-stone-300">
        <span className="font-medium text-stone-200">{gap.targetPlayer}</span>
      </div>

      <p className="text-sm text-stone-400">{gap.description}</p>
    </div>
  );
});
