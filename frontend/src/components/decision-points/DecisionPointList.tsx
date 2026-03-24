import { useMemo } from 'react';
import type { DecisionPointDto, HeatmapDataDto } from '../../types/api';
import DecisionPointCard from './DecisionPointCard';

interface DecisionPointListProps {
  points: DecisionPointDto[];
  heatmapData?: HeatmapDataDto;
}

export default function DecisionPointList({
  points,
  heatmapData,
}: DecisionPointListProps) {
  const sorted = useMemo(
    () => [...points].sort((a, b) => b.compositeScore - a.compositeScore),
    [points],
  );

  if (sorted.length === 0) {
    return (
      <div className="text-center py-12 text-stone-500">
        No decision points identified for this fight.
      </div>
    );
  }

  return (
    <div className="space-y-3">
      <h3 className="text-sm font-medium text-stone-400">
        {sorted.length} key moment{sorted.length !== 1 ? 's' : ''} identified
      </h3>
      {sorted.map((pt) => (
        <DecisionPointCard key={pt.id} point={pt} heatmapData={heatmapData} />
      ))}
    </div>
  );
}
