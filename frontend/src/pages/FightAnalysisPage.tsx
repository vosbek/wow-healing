import { useState, useCallback } from 'react';
import { useParams, Link } from 'react-router-dom';
import { FileBarChart, X } from 'lucide-react';
import { useHeatmapData } from '../api/useHeatmapData';
import { useDecisionPoints } from '../api/useDecisionPoints';
import { useGapOverlapReport } from '../api/useGapOverlapReport';
import PressureHeatmap from '../components/heatmap/PressureHeatmap';
import PullComparisonToggle from '../components/heatmap/PullComparisonToggle';
import DecisionPointList from '../components/decision-points/DecisionPointList';
import GapOverlapReport from '../components/report/GapOverlapReport';
import ErrorBoundary from '../components/ErrorBoundary';
import HeatmapSkeleton from '../components/ui/HeatmapSkeleton';
import ReportSkeleton from '../components/ui/ReportSkeleton';
import Skeleton from '../components/ui/Skeleton';

const TABS = ['Heatmap', 'Decision Points', 'Report'] as const;

function DecisionPointsSkeleton() {
  const items = Array.from({ length: 3 });
  return (
    <div className="space-y-3">
      {items.map((_, i) => (
        <div key={i} className="rounded-lg border border-stone-800 bg-stone-900/60 p-4 space-y-2">
          <Skeleton variant="line" className="h-4 w-48" />
          <Skeleton variant="line" className="h-3 w-full" />
          <Skeleton variant="line" className="h-3 w-2/3" />
        </div>
      ))}
    </div>
  );
}

export default function FightAnalysisPage() {
  const { fightId: fightIdParam } = useParams();
  const fightId = Number(fightIdParam) || 0;
  const [activeTab, setActiveTab] = useState<(typeof TABS)[number]>('Heatmap');
  const [compareMode, setCompareMode] = useState(false);
  const [heatmapFocusMs, setHeatmapFocusMs] = useState<number | null>(null);

  const {
    data: heatmapData,
    isLoading: heatmapLoading,
  } = useHeatmapData(fightId);

  const {
    data: decisionPoints,
    isLoading: dpLoading,
  } = useDecisionPoints(fightId);

  const {
    data: reportData,
    isLoading: reportLoading,
  } = useGapOverlapReport(fightId);

  const handleTimestampClick = useCallback((ms: number) => {
    setHeatmapFocusMs(ms);
    setActiveTab('Heatmap');
  }, []);

  return (
    <div className="h-full flex flex-col">
      {/* Tab bar */}
      <div className="flex items-center gap-1 border-b border-stone-700 px-4">
        <Link
          to="/"
          className="text-xs text-stone-500 hover:text-stone-300 transition-colors mr-4"
        >
          &larr; Back
        </Link>
        {TABS.map((tab) => (
          <button
            key={tab}
            onClick={() => setActiveTab(tab)}
            className={`px-4 py-2 text-sm font-medium transition-colors ${
              activeTab === tab
                ? 'text-emerald-400 border-b-2 border-emerald-400'
                : 'text-stone-400 hover:text-stone-200'
            }`}
          >
            {tab}
          </button>
        ))}
        <div className="ml-auto text-xs text-stone-500 font-mono">
          Fight #{fightId}
        </div>
      </div>

      {/* Tab content */}
      <div className="flex-1 overflow-y-auto p-4">
        {activeTab === 'Heatmap' && (
          <ErrorBoundary>
            <div>
              <div className="mb-3 flex items-center justify-end gap-3">
                {heatmapFocusMs !== null && (
                  <button
                    type="button"
                    onClick={() => setHeatmapFocusMs(null)}
                    className="flex items-center gap-1 text-xs px-2 py-1 rounded bg-stone-800 text-stone-300 hover:bg-stone-700 transition-colors"
                  >
                    <X className="w-3 h-3" /> Clear zoom
                  </button>
                )}
                <PullComparisonToggle
                  enabled={compareMode}
                  onToggle={() => setCompareMode((v) => !v)}
                />
              </div>
              {heatmapLoading ? (
                <HeatmapSkeleton />
              ) : heatmapData ? (
                <PressureHeatmap
                  data={heatmapData}
                  timeWindowMs={
                    heatmapFocusMs !== null
                      ? { start: Math.max(0, heatmapFocusMs - 5000), end: heatmapFocusMs + 5000 }
                      : undefined
                  }
                />
              ) : (
                <div className="text-center py-12 text-stone-500">
                  No heatmap data available for this fight.
                </div>
              )}
            </div>
          </ErrorBoundary>
        )}

        {activeTab === 'Decision Points' && (
          <ErrorBoundary>
            <div>
              {dpLoading ? (
                <DecisionPointsSkeleton />
              ) : decisionPoints ? (
                <DecisionPointList
                  points={decisionPoints}
                  heatmapData={heatmapData}
                />
              ) : (
                <div className="text-center py-12 text-stone-500">
                  No decision point data available.
                </div>
              )}
            </div>
          </ErrorBoundary>
        )}

        {activeTab === 'Report' && (
          <ErrorBoundary>
            <div>
              {reportLoading ? (
                <ReportSkeleton />
              ) : reportData ? (
                <GapOverlapReport
                  data={reportData}
                  onTimestampClick={handleTimestampClick}
                />
              ) : (
                <div className="flex flex-col items-center justify-center py-16 text-stone-500">
                  <FileBarChart className="w-12 h-12 mb-3 opacity-40" />
                  <p className="text-sm">No report data available for this fight.</p>
                </div>
              )}
            </div>
          </ErrorBoundary>
        )}
      </div>
    </div>
  );
}
