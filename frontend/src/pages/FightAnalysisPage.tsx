import { useState } from 'react';
import { useParams } from 'react-router-dom';

const TABS = ['Heatmap', 'Decision Points', 'Report'] as const;

export default function FightAnalysisPage() {
  const { fightId } = useParams();
  const [activeTab, setActiveTab] = useState<(typeof TABS)[number]>('Heatmap');

  return (
    <div className="h-full flex flex-col">
      <div className="flex gap-1 border-b border-stone-700 px-4">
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
      </div>
      <div className="flex-1 flex items-center justify-center">
        <div className="text-center">
          <h1 className="text-2xl font-bold text-emerald-400">{activeTab}</h1>
          <p className="mt-2 text-stone-400">Fight #{fightId} — content coming soon.</p>
        </div>
      </div>
    </div>
  );
}
