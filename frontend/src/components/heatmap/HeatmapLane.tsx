import { memo, useMemo } from 'react';
import { area, curveMonotoneX } from 'd3';
import type { ScaleLinear } from 'd3';
import type { HeatmapPointDto } from '../../types/api';
import { HEALER_COLORS, type HealerSpec } from '../../lib/colors';

interface HeatmapLaneProps {
  dataPoints: HeatmapPointDto[];
  specName: string;
  timeScale: ScaleLinear<number, number>;
  laneY: number;
  laneHeight: number;
  opacity?: number;
}

const DASH_PATTERNS: Record<string, string> = {
  solid: 'none',
  dashed: '6,3',
  dotted: '2,3',
  'dash-dot': '6,3,2,3',
};

function HeatmapLaneInner({
  dataPoints,
  specName,
  timeScale,
  laneY,
  laneHeight,
  opacity = 1,
}: HeatmapLaneProps) {
  const healerStyle = HEALER_COLORS[specName as HealerSpec] ?? {
    color: '#888',
    pattern: 'solid',
    label: specName,
  };

  const areaGen = useMemo(
    () =>
      area<HeatmapPointDto>()
        .x((d) => timeScale(d.timestampMs))
        .y0(laneY + laneHeight)
        .y1((d) => laneY + laneHeight - d.healingPressure * laneHeight)
        .curve(curveMonotoneX),
    [timeScale, laneY, laneHeight],
  );

  const sortedPoints = useMemo(
    () => [...dataPoints].sort((a, b) => a.timestampMs - b.timestampMs),
    [dataPoints],
  );

  const mainPath = useMemo(() => areaGen(sortedPoints) ?? '', [areaGen, sortedPoints]);

  const overlapPoints = useMemo(
    () => sortedPoints.filter((d) => d.isOverlap),
    [sortedPoints],
  );

  const overlapPath = useMemo(() => {
    if (overlapPoints.length === 0) return '';
    return areaGen(overlapPoints) ?? '';
  }, [areaGen, overlapPoints]);

  const gapPoints = useMemo(
    () => sortedPoints.filter((d) => d.isGap),
    [sortedPoints],
  );

  const gapPath = useMemo(() => {
    if (gapPoints.length === 0) return '';
    return areaGen(gapPoints) ?? '';
  }, [areaGen, gapPoints]);

  const strokeDasharray = DASH_PATTERNS[healerStyle.pattern] ?? 'none';

  const lineGen = useMemo(
    () =>
      area<HeatmapPointDto>()
        .x((d) => timeScale(d.timestampMs))
        .y0((d) => laneY + laneHeight - d.healingPressure * laneHeight)
        .y1((d) => laneY + laneHeight - d.healingPressure * laneHeight)
        .curve(curveMonotoneX),
    [timeScale, laneY, laneHeight],
  );

  const linePath = useMemo(() => {
    const path = lineGen(sortedPoints);
    return path ?? '';
  }, [lineGen, sortedPoints]);

  return (
    <g opacity={opacity}>
      <path d={mainPath} fill={healerStyle.color} fillOpacity={0.3} />
      <path
        d={linePath}
        fill="none"
        stroke={healerStyle.color}
        strokeWidth={1.5}
        strokeDasharray={strokeDasharray}
      />
      {overlapPath && (
        <path d={overlapPath} fill="#ef4444" fillOpacity={0.25} />
      )}
      {gapPath && (
        <path d={gapPath} fill="#f59e0b" fillOpacity={0.3} />
      )}
    </g>
  );
}

const HeatmapLane = memo(HeatmapLaneInner);
export default HeatmapLane;
