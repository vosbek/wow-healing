import { BrowserRouter, Routes, Route } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import AppShell from './components/layout/AppShell';
import GrovePage from './pages/GrovePage';
import RaidNightPage from './pages/RaidNightPage';
import BossPage from './pages/BossPage';
import FightAnalysisPage from './pages/FightAnalysisPage';
import ErrorBoundary from './components/ErrorBoundary';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 60_000,
      retry: 1,
    },
  },
});

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter basename="/wow1">
        <ErrorBoundary>
          <Routes>
            <Route element={<AppShell />}>
              <Route path="/" element={<GrovePage />} />
              <Route path="/raids/:date" element={<RaidNightPage />} />
              <Route path="/raids/:date/:bossName" element={<BossPage />} />
              <Route path="/fights/:fightId" element={<FightAnalysisPage />} />
            </Route>
          </Routes>
        </ErrorBoundary>
      </BrowserRouter>
    </QueryClientProvider>
  );
}
