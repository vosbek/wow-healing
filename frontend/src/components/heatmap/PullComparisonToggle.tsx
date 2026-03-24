import { ToggleLeft, ToggleRight } from 'lucide-react';

interface PullComparisonToggleProps {
  enabled: boolean;
  onToggle: () => void;
}

export default function PullComparisonToggle({
  enabled,
  onToggle,
}: PullComparisonToggleProps) {
  return (
    <button
      onClick={onToggle}
      aria-pressed={enabled}
      className={`inline-flex items-center gap-2 px-3 py-1.5 text-xs font-medium rounded-md border transition-colors ${
        enabled
          ? 'border-emerald-500 bg-emerald-500/20 text-emerald-400'
          : 'border-stone-600 text-stone-400 hover:text-stone-200'
      }`}
    >
      {enabled ? (
        <ToggleRight className="w-4 h-4" />
      ) : (
        <ToggleLeft className="w-4 h-4" />
      )}
      Compare Pulls
    </button>
  );
}
