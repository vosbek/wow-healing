import type { GapOverlapReportDto } from '../../types/api';
import OverlapItem from './OverlapItem';
import GapItem from './GapItem';
import OpportunitiesPositives from './OpportunitiesPositives';

interface GapOverlapReportProps {
  data: GapOverlapReportDto;
  onTimestampClick?: (ms: number) => void;
}

export default function GapOverlapReport({
  data,
  onTimestampClick,
}: GapOverlapReportProps) {
  return (
    <div className="space-y-6">
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Overlaps column */}
        <div>
          <h3 className="text-sm font-medium text-stone-300 mb-3">
            Overlaps
            {data.overlaps.length > 0 && (
              <span className="ml-2 text-xs text-stone-500">
                ({data.overlaps.length})
              </span>
            )}
          </h3>
          {data.overlaps.length === 0 ? (
            <p className="text-sm text-stone-500 py-4">
              No overlaps detected in this fight.
            </p>
          ) : (
            <div className="space-y-2">
              {data.overlaps.map((overlap, i) => (
                <OverlapItem
                  key={`${overlap.timestampMs}-${i}`}
                  overlap={overlap}
                  onTimestampClick={onTimestampClick}
                />
              ))}
            </div>
          )}
        </div>

        {/* Gaps column */}
        <div>
          <h3 className="text-sm font-medium text-stone-300 mb-3">
            Gaps
            {data.gaps.length > 0 && (
              <span className="ml-2 text-xs text-stone-500">
                ({data.gaps.length})
              </span>
            )}
          </h3>
          {data.gaps.length === 0 ? (
            <p className="text-sm text-stone-500 py-4">
              No healing gaps detected in this fight.
            </p>
          ) : (
            <div className="space-y-2">
              {data.gaps.map((gap, i) => (
                <GapItem
                  key={`${gap.timestampMs}-${i}`}
                  gap={gap}
                  onTimestampClick={onTimestampClick}
                />
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Full-width bottom: Opportunities & Positives */}
      {data.healerOpportunities.length > 0 && (
        <OpportunitiesPositives
          healerOpportunities={data.healerOpportunities}
        />
      )}
    </div>
  );
}
