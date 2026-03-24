import { memo } from 'react';
import { TrendingUp, TrendingDown, Minus, Skull } from 'lucide-react';
import type { GapItemDto } from '../../types/api';
import { formatTime } from '../../lib/formatTime';

interface GapItemProps {
  gap: GapItemDto;
  onTimestampClick?: (ms: number) => void;
}

function TrendIndicator({ trend }: { trend: GapItemDto['pullTrend'] }) {
  switch (trend) {
    case 'worsening':
      return (
        <span className="inline-flex items-center gap-1 text-red-400 text-xs">
          <TrendingUp className="w-3.5 h-3.5" /> Worsening
        </span>
      );
    case 'improving':
      return (
        <span className="inline-flex items-center gap-1 text-emerald-400 text-xs">
          <TrendingDown className="w-3.5 h-3.5" /> Improving
        </span>
      );
    case 'stable':
      return (
        <span className="inline-flex items-center gap-1 text-stone-400 text-xs">
          <Minus className="w-3.5 h-3.5" /> Stable
        </span>
      );
    case 'new':
      return (
        <span className="inline-flex items-center gap-1 text-xs">
          <span className="px-1.5 py-0.5 rounded bg-blue-500/20 text-blue-400 font-medium">
            NEW
          </span>
        </span>
      );
  }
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
            <Skull className="w-4 h-4 text-red-400" />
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
