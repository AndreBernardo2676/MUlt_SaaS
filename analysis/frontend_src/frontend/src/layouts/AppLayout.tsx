import { Outlet } from 'react-router-dom';
import { Sidebar } from '@/components/layout/Sidebar';

export function AppLayout() {
  return (
    <div className="min-h-screen bg-[#FAF7F2] flex">
      <Sidebar />
      <main className="flex-1 ml-64 min-h-screen flex flex-col">
        <div className="flex-1 animate-fade-in">
          <Outlet />
        </div>
      </main>
    </div>
  );
}
