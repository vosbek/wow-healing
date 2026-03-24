import { useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { Loader2, FileBarChart } from 'lucide-react';
import { useHeatmapData } from '../api/useHeatmapData';
import { useDecisionPoints } from '../api/useDecisionPoints';
import PressureHeatmap from '../components/heatmap/PressureHeatmap';
import PullComparisonToggle from '../components/heatmap/PullComparisonToggle';
import DecisionPointList from '../components/decision-points/DecisionPointList';

const TABS = ['Heatmap', 'Decision Points', 'Report'] as const;

function LoadingSpinner() {
  return (
    <div className="flex items-center justify-center py-16">
      <Loader2 className="w-6 h-6 text-emerald-400 animate-spin" />
      <span className="ml-2 text-stone-400 text-sm">Loading...</span>
    </div>
  );
}

export default function FightAnalysisPage() {
  const { fightId: fightIdParam } = useParams();
  const fightId = Number(fightIdParam) || 0;
  const [activeTab, setActiveTab] = useState<(typeof TABS)[number]>('Heatmap');
  const [compareMode, setCompareMode] = useState(false);

  const {
    data: heatmapData,
    isLoading: heatmapLoading,
  } = useHeatmapData(fightId);

  const {
    data: decisionPoints,
    isLoading: dpLoading,
  } = useDecisionPoints(fightId);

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
          <div>
            <div className="mb-3 flex justify-end">
              <PullComparisonToggle
                enabled={compareMode}
                onToggle={() => setCompareMode((v) => !v)}
              />
            </div>
            {heatmapLoading ? (
              <LoadingSpinner />
            ) : heatmapData ? (
              <PressureHeatmap data={heatmapData} />
            ) : (
              <div className="text-center py-12 text-stone-500">
                No heatmap data available for this fight.
              </div>
            )}
          </div>
        )}

        {activeTab === 'Decision Points' && (
          <div>
            {dpLoading ? (
              <LoadingSpinner />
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
        )}

        {activeTab === 'Report' && (
          <div className="flex flex-col items-center justify-center py-16 text-stone-500">
            <FileBarChart className="w-12 h-12 mb-3 opacity-40" />
            <p className="text-sm">Gap &amp; Overlap Report coming soon</p>
          </div>
        )}
      </div>
    </div>
  );
}
