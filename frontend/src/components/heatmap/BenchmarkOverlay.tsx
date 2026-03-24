import type { ScaleLinear } from 'd3';
import type { HeatmapLaneDto } from '../../types/api';
import HeatmapLane from './HeatmapLane';

interface BenchmarkOverlayProps {
  baseline: HeatmapLaneDto[];
  timeScale: ScaleLinear<number, number>;
  laneHeight: number;
  laneYMap: Map<number, number>;
}

export default function BenchmarkOverlay({
  baseline,
  timeScale,
  laneHeight,
  laneYMap,
}: BenchmarkOverlayProps) {
  return (
    <g className="benchmark-overlay">
      {baseline.map((lane) => {
        const y = laneYMap.get(lane.healerId);
        if (y === undefined) return null;
        return (
          <HeatmapLane
            key={`bench-${lane.healerId}`}
            dataPoints={lane.dataPoints}
            specName={lane.specName}
            timeScale={timeScale}
            laneY={y}
            laneHeight={laneHeight}
            opacity={0.2}
          />
        );
      })}
    </g>
  );
}
