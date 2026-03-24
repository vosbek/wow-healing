import type { HeatmapDataDto } from '../../types/api';
import PressureHeatmap from './PressureHeatmap';

interface HeatmapZoomProps {
  data: HeatmapDataDto;
  centerTimestampMs: number;
}

export default function HeatmapZoom({ data, centerTimestampMs }: HeatmapZoomProps) {
  const start = Math.max(0, centerTimestampMs - 5000);
  const end = Math.min(data.durationMs, centerTimestampMs + 5000);

  return (
    <div className="mt-3 rounded-lg border border-stone-700 bg-stone-900/50 p-2">
      <div className="text-xs text-stone-500 mb-1">
        10-second window around this moment
      </div>
      <PressureHeatmap
        data={data}
        timeWindowMs={{ start, end }}
      />
    </div>
  );
}
