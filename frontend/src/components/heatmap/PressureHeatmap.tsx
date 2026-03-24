import { useRef, useEffect, useMemo, useState, useCallback } from 'react';
import { scaleLinear, axisBottom, select } from 'd3';
import type { HeatmapDataDto } from '../../types/api';
import { HEALER_COLORS, type HealerSpec } from '../../lib/colors';
import HeatmapLane from './HeatmapLane';
import BossTimeline from './BossTimeline';
import BenchmarkOverlay from './BenchmarkOverlay';

interface PressureHeatmapProps {
  data: HeatmapDataDto;
  width?: number;
  timeWindowMs?: { start: number; end: number };
}

const MARGIN = { top: 8, right: 20, bottom: 30, left: 110 };
const LANE_HEIGHT = 60;
const LANE_GAP = 4;
const BOSS_TIMELINE_HEIGHT = 40;

const formatTime = (ms: number) => {
  const s = Math.floor(ms / 1000);
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
};

export default function PressureHeatmap({
  data,
  width: propWidth,
  timeWindowMs,
}: PressureHeatmapProps) {
  const containerRef = useRef<HTMLDivElement>(null);
  const xAxisRef = useRef<SVGGElement>(null);
  const [containerWidth, setContainerWidth] = useState(propWidth ?? 900);
  const [tooltip, setTooltip] = useState<{
    x: number;
    y: number;
    healerName: string;
    specName: string;
    pressure: number;
    time: string;
  } | null>(null);
  const [showBenchmark, setShowBenchmark] = useState(false);

  useEffect(() => {
    if (propWidth) {
      setContainerWidth(propWidth);
      return;
    }
    const el = containerRef.current;
    if (!el) return;
    const obs = new ResizeObserver((entries) => {
      const w = entries[0]?.contentRect.width;
      if (w && w > 0) setContainerWidth(w);
    });
    obs.observe(el);
    return () => obs.disconnect();
  }, [propWidth]);

  const lanes = data.lanes;
  const chartWidth = containerWidth - MARGIN.left - MARGIN.right;
  const chartHeight = lanes.length * (LANE_HEIGHT + LANE_GAP) - LANE_GAP;
  const svgHeight = chartHeight + MARGIN.top + MARGIN.bottom + BOSS_TIMELINE_HEIGHT;

  const startMs = timeWindowMs?.start ?? 0;
  const endMs = timeWindowMs?.end ?? data.durationMs;

  const timeScale = useMemo(
    () => scaleLinear().domain([startMs, endMs]).range([0, chartWidth]),
    [startMs, endMs, chartWidth],
  );

  const laneYMap = useMemo(() => {
    const map = new Map<number, number>();
    lanes.forEach((lane, i) => {
      map.set(lane.healerId, i * (LANE_HEIGHT + LANE_GAP));
    });
    return map;
  }, [lanes]);

  useEffect(() => {
    if (!xAxisRef.current) return;
    const axis = axisBottom(timeScale)
      .ticks(Math.max(Math.floor(chartWidth / 80), 4))
      .tickFormat((d) => formatTime(d as number));
    select(xAxisRef.current).call(axis);
    select(xAxisRef.current)
      .selectAll('text')
      .attr('fill', '#a8a29e')
      .attr('font-size', '11px');
    select(xAxisRef.current).selectAll('line,path').attr('stroke', '#57534e');
  }, [timeScale, chartWidth]);

  const handleMouseMove = useCallback(
    (e: React.MouseEvent<SVGSVGElement>) => {
      const svg = e.currentTarget;
      const rect = svg.getBoundingClientRect();
      const mx = e.clientX - rect.left - MARGIN.left;
      const my = e.clientY - rect.top - MARGIN.top - BOSS_TIMELINE_HEIGHT;

      if (mx < 0 || mx > chartWidth || my < 0 || my > chartHeight) {
        setTooltip(null);
        return;
      }

      const laneIndex = Math.floor(my / (LANE_HEIGHT + LANE_GAP));
      if (laneIndex < 0 || laneIndex >= lanes.length) {
        setTooltip(null);
        return;
      }

      const lane = lanes[laneIndex];
      const timeMs = timeScale.invert(mx);
      const closest = lane.dataPoints.reduce((best, pt) =>
        Math.abs(pt.timestampMs - timeMs) < Math.abs(best.timestampMs - timeMs) ? pt : best,
      );

      setTooltip({
        x: e.clientX - rect.left,
        y: e.clientY - rect.top,
        healerName: lane.healerName,
        specName: lane.specName,
        pressure: closest.healingPressure,
        time: formatTime(closest.timestampMs),
      });
    },
    [chartWidth, chartHeight, lanes, timeScale],
  );

  return (
    <div ref={containerRef} className="relative w-full">
      {data.benchmarkBaseline && data.benchmarkBaseline.length > 0 && (
        <div className="flex justify-end mb-2">
          <button
            onClick={() => setShowBenchmark((v) => !v)}
            className={`px-3 py-1 text-xs rounded-md border transition-colors ${
              showBenchmark
                ? 'border-emerald-500 bg-emerald-500/20 text-emerald-400'
                : 'border-stone-600 text-stone-400 hover:text-stone-200'
            }`}
          >
            {showBenchmark ? 'Hide Benchmark' : 'Show Benchmark'}
          </button>
        </div>
      )}

      <svg
        width={containerWidth}
        height={svgHeight}
        onMouseMove={handleMouseMove}
        onMouseLeave={() => setTooltip(null)}
        className="select-none"
      >
        {/* Boss Timeline */}
        <g transform={`translate(${MARGIN.left}, ${MARGIN.top})`}>
          <BossTimeline
            phaseMarkers={data.phaseMarkers}
            bossEvents={data.bossEvents}
            timeScale={timeScale}
            width={chartWidth}
            height={BOSS_TIMELINE_HEIGHT}
          />
        </g>

        {/* Main chart area */}
        <g transform={`translate(${MARGIN.left}, ${MARGIN.top + BOSS_TIMELINE_HEIGHT})`}>
          {/* Phase marker lines extending through lanes */}
          {data.phaseMarkers.map((pm, i) => (
            <line
              key={`phase-line-${i}`}
              x1={timeScale(pm.timestampMs)}
              y1={0}
              x2={timeScale(pm.timestampMs)}
              y2={chartHeight}
              stroke="#57534e"
              strokeWidth={1}
              strokeDasharray="4,2"
            />
          ))}

          {/* Lane backgrounds and labels */}
          {lanes.map((lane, i) => {
            const y = i * (LANE_HEIGHT + LANE_GAP);
            const style = HEALER_COLORS[lane.specName as HealerSpec];
            return (
              <g key={`label-${lane.healerId}`}>
                <rect
                  x={0}
                  y={y}
                  width={chartWidth}
                  height={LANE_HEIGHT}
                  fill={i % 2 === 0 ? '#1c1917' : '#0c0a09'}
                  fillOpacity={0.5}
                />
                <text
                  x={-8}
                  y={y + LANE_HEIGHT / 2}
                  textAnchor="end"
                  dominantBaseline="central"
                  fill={style?.color ?? '#a8a29e'}
                  fontSize={12}
                  fontWeight={500}
                >
                  {lane.healerName}
                </text>
                <text
                  x={-8}
                  y={y + LANE_HEIGHT / 2 + 14}
                  textAnchor="end"
                  dominantBaseline="central"
                  fill="#78716c"
                  fontSize={10}
                >
                  {style?.label ?? lane.specName}
                </text>
              </g>
            );
          })}

          {/* Benchmark overlay */}
          {showBenchmark && data.benchmarkBaseline && (
            <BenchmarkOverlay
              baseline={data.benchmarkBaseline}
              timeScale={timeScale}
              laneHeight={LANE_HEIGHT}
              laneYMap={laneYMap}
            />
          )}

          {/* Healer lanes */}
          {lanes.map((lane, i) => {
            const y = i * (LANE_HEIGHT + LANE_GAP);
            const filteredPoints = timeWindowMs
              ? lane.dataPoints.filter(
                  (p) => p.timestampMs >= startMs && p.timestampMs <= endMs,
                )
              : lane.dataPoints;
            return (
              <HeatmapLane
                key={lane.healerId}
                dataPoints={filteredPoints}
                specName={lane.specName}
                timeScale={timeScale}
                laneY={y}
                laneHeight={LANE_HEIGHT}
              />
            );
          })}

          {/* X Axis */}
          <g ref={xAxisRef} transform={`translate(0, ${chartHeight})`} />
        </g>
      </svg>

      {/* Tooltip */}
      {tooltip && (
        <div
          className="absolute pointer-events-none z-50 bg-stone-800 border border-stone-600 rounded-lg px-3 py-2 text-xs shadow-lg"
          style={{
            left: tooltip.x + 12,
            top: tooltip.y - 10,
          }}
        >
          <div className="text-stone-200 font-medium">{tooltip.healerName}</div>
          <div className="text-stone-400">{tooltip.specName}</div>
          <div className="mt-1 text-emerald-400">
            {tooltip.time} &mdash; Pressure: {(tooltip.pressure * 100).toFixed(0)}%
          </div>
        </div>
      )}
    </div>
  );
}
