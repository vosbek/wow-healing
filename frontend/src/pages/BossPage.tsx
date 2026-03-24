import { useParams } from 'react-router-dom';

export default function BossPage() {
  const { date, bossName } = useParams();
  return (
    <div className="flex items-center justify-center h-full">
      <div className="text-center">
        <h1 className="text-3xl font-bold text-emerald-400">{bossName}</h1>
        <p className="mt-2 text-stone-400">Raid night: {date}</p>
      </div>
    </div>
  );
}
