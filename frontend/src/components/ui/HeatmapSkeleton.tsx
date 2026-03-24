import Skeleton from './Skeleton';

export default function HeatmapSkeleton() {
  const lanes = Array.from({ length: 5 });

  return (
    <div className="space-y-3">
      {/* Header bar placeholders */}
      <div className="flex items-center gap-3">
        <Skeleton variant="line" className="h-5 w-40" />
        <Skeleton variant="line" className="h-5 w-24" />
      </div>

      {/* Timeline axis placeholder */}
      <Skeleton variant="line" className="h-3 w-full rounded" />

      {/* Healer lane placeholders */}
      <div className="space-y-2">
        {lanes.map((_, i) => (
          <div key={i} className="flex items-center gap-3">
            {/* Healer name */}
            <Skeleton variant="line" className="h-4 w-28 shrink-0" />
            {/* Lane rect */}
            <Skeleton variant="rect" className="h-14 flex-1" />
          </div>
        ))}
      </div>
    </div>
  );
}
