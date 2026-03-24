import { memo } from 'react';
import { motion } from 'framer-motion';

interface SynergyVineProps {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
  strength?: number;
}

export default memo(function SynergyVine({
  x1,
  y1,
  x2,
  y2,
  strength = 0.5,
}: SynergyVineProps) {
  // Compute a curved path using a quadratic bezier
  const midX = (x1 + x2) / 2;
  const midY = (y1 + y2) / 2;

  // Offset the control point perpendicular to the line for a natural curve
  const dx = x2 - x1;
  const dy = y2 - y1;
  const len = Math.sqrt(dx * dx + dy * dy) || 1;
  const curveOffset = len * 0.15;

  // Perpendicular direction
  const cx = midX + (-dy / len) * curveOffset;
  const cy = midY + (dx / len) * curveOffset;

  const d = `M ${x1} ${y1} Q ${cx} ${cy} ${x2} ${y2}`;
  const strokeWidth = 1 + strength * 3; // 1-4px range

  return (
    <motion.path
      d={d}
      stroke="#059669"
      strokeWidth={strokeWidth}
      strokeOpacity={0.3 + strength * 0.3}
      fill="none"
      strokeLinecap="round"
      initial={{ pathLength: 0 }}
      animate={{ pathLength: 1 }}
      transition={{ duration: 1.2, ease: 'easeOut' }}
    />
  );
})
