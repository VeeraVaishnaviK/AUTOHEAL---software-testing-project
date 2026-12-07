import { useState } from 'react';
import Sidebar from '../components/Sidebar';
import Header from '../components/Header';

const TITLES = {
  dashboard: 'Dashboard Overview',
  suites: 'Test Suites',
  execution: 'Test Execution',
  logs: 'Live Execution Logs',
  healing: 'Healing Center',
  compare: 'Locator Comparison',
  reports: 'Execution Reports',
  settings: 'Framework Settings',
};

export default function MainLayout({ activePage, onNavigate, sseConnected, children }) {
  const [mobileOpen, setMobileOpen] = useState(false);

  return (
    <div className="min-h-screen flex bg-slate-50">
      <Sidebar
        activePage={activePage}
        onNavigate={onNavigate}
        mobileOpen={mobileOpen}
        onClose={() => setMobileOpen(false)}
      />
      <div className="flex-1 flex flex-col min-w-0">
        <Header
          title={TITLES[activePage] || 'AutoHeal'}
          sseConnected={sseConnected}
          onMenuClick={() => setMobileOpen(true)}
        />
        <main className="flex-1 p-4 lg:p-6 max-w-7xl w-full mx-auto">
          {children}
        </main>
      </div>
    </div>
  );
}
