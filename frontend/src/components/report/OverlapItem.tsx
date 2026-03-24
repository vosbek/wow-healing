import { memo } from 'react';
import type { OverlapItemDto } from '../../types/api';
import { formatTime } from '../../lib/formatTime';
import TrendIndicator from './TrendIndicator';

interface OverlapItemProps {
  overlap: OverlapItemDto;
  onTimestampClick?: (ms: number) => void;
}

export default memo(function OverlapItem({
  overlap,
  onTimestampClick,
}: OverlapItemProps) {
  return (
    <div className="rounded-lg bg-stone-900 border border-stone-800 p-3 space-y-2">
      <div className="flex items-center justify-between gap-2">
        <button
          type="button"
          onClick={() => onTimestampClick?.(overlap.timestampMs)}
          aria-label={`Jump to ${formatTime(overlap.timestampMs)}`}
          className="font-mono text-xs px-2 py-0.5 rounded bg-stone-800 text-emerald-400 hover:bg-stone-700 transition-colors cursor-pointer"
        >
          {formatTime(overlap.timestampMs)}
        </button>
        <TrendIndicator trend={overlap.pullTrend} />
      </div>

      <p className="text-sm text-stone-300">{overlap.description}</p>

      {overlap.healersInvolved.length > 0 && (
        <div className="flex flex-wrap gap-1">
          {overlap.healersInvolved.map((healer) => (
            <span
              key={healer}
              className="text-xs px-2 py-0.5 rounded-full bg-stone-800 text-stone-300"
            >
              {healer}
            </span>
          ))}
        </div>
      )}

      {overlap.cooldownsUsed.length > 0 && (
        <div className="flex flex-wrap gap-1">
          {overlap.cooldownsUsed.map((cd) => (
            <span
              key={cd}
              className="text-xs px-1.5 py-0.5 rounded bg-stone-800/60 text-stone-400 border border-stone-700"
            >
              {cd}
            </span>
          ))}
        </div>
      )}

      <div className="text-xs text-red-400">
        Wasted healing:{' '}
        <span className="font-mono font-medium">
          {overlap.wastedHealing.toLocaleString()}
        </span>
      </div>
    </div>
  );
});
