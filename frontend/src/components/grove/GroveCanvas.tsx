import { useEffect, useId, useMemo, useRef, useState } from 'react';
import {
  forceSimulation,
  forceCenter,
  forceManyBody,
  forceCollide,
  type SimulationNodeDatum,
} from 'd3';
import type { HealerDto } from '../../types/api';
import HealerTree from './HealerTree';
import SynergyVine from './SynergyVine';

interface GroveCanvasProps {
  healers: HealerDto[];
}

interface HealerNode extends SimulationNodeDatum {
  healer: HealerDto;
}

export default function GroveCanvas({ healers }: GroveCanvasProps) {
  const filterId = useId();
  const [nodes, setNodes] = useState<HealerNode[]>([]);
  const simulationRef = useRef<ReturnType<typeof forceSimulation<HealerNode>> | null>(null);

  useEffect(() => {
    if (healers.length === 0) return;

    const initialNodes: HealerNode[] = healers.map((healer, i) => ({
      healer,
      x: Math.cos((2 * Math.PI * i) / healers.length) * 100,
      y: Math.sin((2 * Math.PI * i) / healers.length) * 80,
    }));

    const sim = forceSimulation(initialNodes)
      .force('center', forceCenter(0, 0))
      .force('charge', forceManyBody().strength(-300))
      .force('collide', forceCollide<HealerNode>(60))
      .alphaDecay(0.05)
      .on('tick', () => {
        setNodes([...initialNodes]);
      });

    simulationRef.current = sim;

    return () => {
      sim.stop();
    };
  }, [healers]);

  const pairs = useMemo(() => {
    const result: Array<[number, number]> = [];
    for (let i = 0; i < nodes.length; i++) {
      for (let j = i + 1; j < nodes.length; j++) {
        result.push([i, j]);
      }
    }
    return result;
  }, [nodes.length]);

  return (
    <div className="w-full flex justify-center">
      <svg
        viewBox="-300 -250 600 500"
        role="img"
        aria-label={`Healing grove visualization showing ${nodes.length} healers`}
        className="w-full max-w-3xl h-auto"
        style={{ minHeight: 400 }}
      >
        {/* Glow filter for canopy highlights */}
        <defs>
          <filter id={`glow-${filterId}`}>
            <feGaussianBlur stdDeviation="3" result="blur" />
            <feMerge>
              <feMergeNode in="blur" />
              <feMergeNode in="SourceGraphic" />
            </feMerge>
          </filter>
        </defs>

        {/* Synergy vines (render behind trees) */}
        {pairs.map(([i, j]) => {
          const a = nodes[i];
          const b = nodes[j];
          if (a.x == null || a.y == null || b.x == null || b.y == null) return null;
          return (
            <SynergyVine
              key={`vine-${i}-${j}`}
              x1={a.x}
              y1={a.y}
              x2={b.x}
              y2={b.y}
              strength={0.5}
            />
          );
        })}

        {/* Healer trees */}
        {nodes.map((node, i) => {
          if (node.x == null || node.y == null) return null;
          return (
            <HealerTree
              key={node.healer.id ?? i}
              x={node.x}
              y={node.y}
              healer={node.healer}
              glowFilterId={`glow-${filterId}`}
            />
          );
        })}
      </svg>
    </div>
  );
}
