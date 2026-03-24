import type { ScaleLinear } from 'd3';
import type { PhaseMarkerDto, BossEventDto } from '../../types/api';

interface BossTimelineProps {
  phaseMarkers: PhaseMarkerDto[];
  bossEvents: BossEventDto[];
  timeScale: ScaleLinear<number, number>;
  width: number;
  height?: number;
}

const TIMELINE_HEIGHT = 40;

export default function BossTimeline({
  phaseMarkers,
  bossEvents,
  timeScale,
  width,
  height = TIMELINE_HEIGHT,
}: BossTimelineProps) {
  const maxDamage = Math.max(...bossEvents.map((e) => e.damageAmount), 1);

  return (
    <svg width={width} height={height} className="overflow-visible">
      {/* Background */}
      <rect width={width} height={height} fill="transparent" />

      {/* Phase markers */}
      {phaseMarkers.map((pm, i) => {
        const x = timeScale(pm.timestampMs);
        return (
          <g key={`phase-${i}`}>
            <line
              x1={x}
              y1={0}
              x2={x}
              y2={height}
              stroke="#a8a29e"
              strokeWidth={1}
              strokeDasharray="4,2"
            />
            <text
              x={x + 4}
              y={12}
              fill="#d6d3d1"
              fontSize={10}
              fontWeight={500}
            >
              {pm.phaseName}
            </text>
          </g>
        );
      })}

      {/* Boss ability markers */}
      {bossEvents.map((evt, i) => {
        const x = timeScale(evt.timestampMs);
        const triSize = 4 + (evt.damageAmount / maxDamage) * 4;
        return (
          <g key={`evt-${i}`}>
            <polygon
              points={`${x},${height - triSize * 2} ${x - triSize},${height} ${x + triSize},${height}`}
              fill="#ef4444"
              fillOpacity={0.8}
            />
            <title>{`${evt.description} (${evt.damageAmount.toLocaleString()} dmg)`}</title>
          </g>
        );
      })}
    </svg>
  );
}
