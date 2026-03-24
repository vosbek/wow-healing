import { memo, useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { ChevronDown, ChevronRight, AlertTriangle, Layers, Repeat } from 'lucide-react';
import type { DecisionPointDto, HeatmapDataDto } from '../../types/api';
import { HEALER_COLORS, type HealerSpec } from '../../lib/colors';
import HeatmapZoom from '../heatmap/HeatmapZoom';

interface DecisionPointCardProps {
  point: DecisionPointDto;
  heatmapData?: HeatmapDataDto;
}

const formatTime = (ms: number) => {
  const s = Math.floor(ms / 1000);
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
};

function scoreColor(score: number): string {
  if (score >= 0.8) return 'bg-red-500/20 text-red-400 border-red-500/30';
  if (score >= 0.5) return 'bg-amber-500/20 text-amber-400 border-amber-500/30';
  return 'bg-emerald-500/20 text-emerald-400 border-emerald-500/30';
}

function DecisionPointCardInner({ point, heatmapData }: DecisionPointCardProps) {
  const [expanded, setExpanded] = useState(false);

  return (
    <div className="rounded-lg border border-stone-700 bg-stone-900/60 overflow-hidden">
      <button
        onClick={() => setExpanded((v) => !v)}
        className="w-full flex items-center gap-3 px-4 py-3 text-left hover:bg-stone-800/40 transition-colors"
      >
        {expanded ? (
          <ChevronDown className="w-4 h-4 text-stone-500 shrink-0" />
        ) : (
          <ChevronRight className="w-4 h-4 text-stone-500 shrink-0" />
        )}

        {/* Timestamp badge */}
        <span className="text-xs font-mono bg-stone-800 text-stone-300 px-2 py-0.5 rounded border border-stone-600 shrink-0">
          {formatTime(point.timestampMs)}
        </span>

        {/* Score badge */}
        <span
          className={`text-xs font-medium px-2 py-0.5 rounded border shrink-0 ${scoreColor(point.compositeScore)}`}
        >
          {(point.compositeScore * 100).toFixed(0)}
        </span>

        {/* Description */}
        <span className="text-sm text-stone-200 truncate flex-1">
          {point.description}
        </span>

        {/* Indicator icons */}
        <div className="flex items-center gap-1.5 shrink-0">
          {point.overlapDetected && (
            <Layers className="w-3.5 h-3.5 text-red-400" title="Overlap detected" />
          )}
          {point.gapDetected && (
            <AlertTriangle className="w-3.5 h-3.5 text-amber-400" title="Gap detected" />
          )}
          {point.persistentAcrossPulls && (
            <span className="text-[10px] font-medium bg-purple-500/20 text-purple-400 border border-purple-500/30 px-1.5 py-0.5 rounded">
              <Repeat className="w-3 h-3 inline mr-0.5" />
              Persistent
            </span>
          )}
        </div>
      </button>

      <AnimatePresence>
        {expanded && (
          <motion.div
            initial={{ height: 0, opacity: 0 }}
            animate={{ height: 'auto', opacity: 1 }}
            exit={{ height: 0, opacity: 0 }}
            transition={{ duration: 0.2 }}
            className="overflow-hidden"
          >
            <div className="px-4 pb-4 space-y-3 border-t border-stone-700/50 pt-3">
              {/* Raid health delta */}
              <div className="text-xs text-stone-400">
                Raid health delta:{' '}
                <span
                  className={
                    point.raidHealthDelta < 0 ? 'text-red-400' : 'text-emerald-400'
                  }
                >
                  {point.raidHealthDelta > 0 ? '+' : ''}
                  {(point.raidHealthDelta * 100).toFixed(1)}%
                </span>
              </div>

              {/* Healer actions */}
              <div>
                <div className="text-xs text-stone-500 mb-1.5">Healer Actions</div>
                <div className="flex flex-wrap gap-1.5">
                  {point.healerActions.map((ha, i) => {
                    const style = HEALER_COLORS[ha.specName as HealerSpec];
                    return (
                      <span
                        key={i}
                        className="inline-flex items-center gap-1 text-xs px-2 py-1 rounded-full border"
                        style={{
                          borderColor: style?.color ?? '#78716c',
                          color: style?.color ?? '#d6d3d1',
                          backgroundColor: `${style?.color ?? '#78716c'}15`,
                        }}
                      >
                        <span className="font-medium">{ha.healerName}</span>
                        <span className="opacity-70">{ha.spellName}</span>
                      </span>
                    );
                  })}
                </div>
              </div>

              {/* Benchmark comparison */}
              {point.benchmarkActions && point.benchmarkActions.length > 0 && (
                <div>
                  <div className="text-xs text-stone-500 mb-1.5">
                    Benchmark Comparison
                  </div>
                  <div className="flex flex-wrap gap-1.5">
                    {point.benchmarkActions.map((ha, i) => (
                      <span
                        key={i}
                        className="inline-flex items-center gap-1 text-xs px-2 py-1 rounded-full border border-stone-600 text-stone-400 bg-stone-800/50"
                      >
                        <span className="font-medium">{ha.healerName}</span>
                        <span className="opacity-70">{ha.spellName}</span>
                      </span>
                    ))}
                  </div>
                </div>
              )}

              {/* Mini heatmap zoom */}
              {heatmapData && (
                <HeatmapZoom
                  data={heatmapData}
                  centerTimestampMs={point.timestampMs}
                />
              )}
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}

const DecisionPointCard = memo(DecisionPointCardInner);
export default DecisionPointCard;
