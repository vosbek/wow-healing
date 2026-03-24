import { memo } from 'react';
import type { HealerDto } from '../../types/api';
import { HEALER_COLORS, type HealerSpec } from '../../lib/colors';

interface HealerTreeProps {
  x: number;
  y: number;
  healer: HealerDto;
  glowFilterId?: string;
}

function getHealerColor(healer: HealerDto): { color: string; label: string } {
  const key = `${healer.specName} ${healer.className}` as HealerSpec;
  const entry = HEALER_COLORS[key];
  if (entry) return { color: entry.color, label: entry.label };
  return { color: '#6b7280', label: healer.specName };
}

export default memo(function HealerTree({ x, y, healer, glowFilterId = 'glow' }: HealerTreeProps) {
  const { color, label } = getHealerColor(healer);
  const trunkHeight = 28;
  const canopyRadius = 22;

  return (
    <g transform={`translate(${x}, ${y})`}>
      {/* Trunk */}
      <rect
        x={-4}
        y={-trunkHeight / 2}
        width={8}
        height={trunkHeight}
        rx={2}
        fill="#78350f"
        opacity={0.85}
      />

      {/* Canopy */}
      <circle
        cx={0}
        cy={-trunkHeight / 2 - canopyRadius + 6}
        r={canopyRadius}
        fill={color}
        opacity={0.85}
        stroke={color}
        strokeWidth={2}
        strokeOpacity={0.4}
      />

      {/* Inner canopy highlight */}
      <circle
        cx={-4}
        cy={-trunkHeight / 2 - canopyRadius + 2}
        r={canopyRadius * 0.55}
        fill={color}
        opacity={0.3}
        filter={`url(#${glowFilterId})`}
      />

      {/* Healer name */}
      <text
        y={trunkHeight / 2 + 16}
        textAnchor="middle"
        fill="#d6d3d1"
        fontSize={12}
        fontWeight={600}
      >
        {healer.characterName}
      </text>

      {/* Spec label + item level */}
      <text
        y={trunkHeight / 2 + 30}
        textAnchor="middle"
        fill="#78716c"
        fontSize={10}
      >
        {label} &middot; {healer.itemLevel} ilvl
      </text>
    </g>
  );
});
