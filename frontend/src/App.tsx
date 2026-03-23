import { BrowserRouter, Routes, Route } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';

const queryClient = new QueryClient();

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter basename="/wow1">
        <Routes>
          <Route path="/" element={<div className="min-h-screen bg-gray-900 text-white flex items-center justify-center text-2xl">Grove Mind — Coming Soon</div>} />
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  );
}
