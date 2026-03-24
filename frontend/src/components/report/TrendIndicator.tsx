import { TrendingUp, TrendingDown, Minus } from 'lucide-react';

type PullTrend = 'improving' | 'worsening' | 'stable' | 'new';

export default function TrendIndicator({ trend }: { trend: PullTrend }) {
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
