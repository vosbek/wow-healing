import { useParams } from 'react-router-dom';

export default function RaidNightPage() {
  const { date } = useParams();
  return (
    <div className="flex items-center justify-center h-full">
      <div className="text-center">
        <h1 className="text-3xl font-bold text-emerald-400">Raid Night</h1>
        <p className="mt-2 text-stone-400">{date}</p>
      </div>
    </div>
  );
}
