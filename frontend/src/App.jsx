import { useState } from 'react';
import MainLayout from './layouts/MainLayout';
import { useEventSource } from './hooks/useEventSource';
import Dashboard from './pages/Dashboard';
import TestSuites from './pages/TestSuites';
import TestExecution from './pages/TestExecution';
import LiveLogs from './pages/LiveLogs';
import HealingCenter from './pages/HealingCenter';
import LocatorComparison from './pages/LocatorComparison';
import Reports from './pages/Reports';
import Settings from './pages/Settings';

export default function App() {
  const [activePage, setActivePage] = useState('dashboard');
  const [selectedSuite, setSelectedSuite] = useState('all');
  const [selectedHealing, setSelectedHealing] = useState(null);
  const { events, connected, clearEvents } = useEventSource();

  const handleRunSuite = (suiteId) => {
    setSelectedSuite(suiteId);
    setActivePage('execution');
  };

  const handleInspectHealing = (record) => {
    setSelectedHealing(record);
    setActivePage('compare');
  };

  return (
    <MainLayout activePage={activePage} onNavigate={setActivePage} sseConnected={connected}>
      {activePage === 'dashboard' && <Dashboard onNavigate={setActivePage} />}
      {activePage === 'suites' && <TestSuites onRunSuite={handleRunSuite} />}
      {activePage === 'execution' && <TestExecution initialSuite={selectedSuite} events={events} />}
      {activePage === 'logs' && <LiveLogs events={events} onClear={clearEvents} />}
      {activePage === 'healing' && <HealingCenter onInspect={handleInspectHealing} />}
      {activePage === 'compare' && <LocatorComparison selectedRecord={selectedHealing} />}
      {activePage === 'reports' && <Reports />}
      {activePage === 'settings' && <Settings />}
    </MainLayout>
  );
}
