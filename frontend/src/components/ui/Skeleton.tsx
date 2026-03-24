interface SkeletonProps {
  variant?: 'line' | 'circle' | 'rect';
  className?: string;
}

const variantClasses: Record<NonNullable<SkeletonProps['variant']>, string> = {
  line: 'h-4 w-full rounded',
  circle: 'h-10 w-10 rounded-full',
  rect: 'h-24 w-full rounded-lg',
};

export default function Skeleton({ variant = 'line', className = '' }: SkeletonProps) {
  return (
    <div
      className={`animate-pulse bg-stone-800 ${variantClasses[variant]} ${className}`}
    />
  );
}
