import Skeleton from './Skeleton';

function CardSkeleton() {
  return (
    <div className="rounded-lg border border-stone-800 bg-stone-900/60 p-4 space-y-3">
      <Skeleton variant="line" className="h-4 w-32" />
      <Skeleton variant="line" className="h-3 w-full" />
      <Skeleton variant="line" className="h-3 w-3/4" />
    </div>
  );
}

export default function ReportSkeleton() {
  const cards = Array.from({ length: 4 });

  return (
    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
      {/* Gaps column */}
      <div className="space-y-3">
        <Skeleton variant="line" className="h-5 w-36 mb-2" />
        {cards.map((_, i) => (
          <CardSkeleton key={`gap-${i}`} />
        ))}
      </div>

      {/* Overlaps column */}
      <div className="space-y-3">
        <Skeleton variant="line" className="h-5 w-36 mb-2" />
        {cards.map((_, i) => (
          <CardSkeleton key={`overlap-${i}`} />
        ))}
      </div>
    </div>
  );
}
