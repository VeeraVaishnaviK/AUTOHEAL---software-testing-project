import { useEffect, useState } from 'react';
import { api } from '../services/api';
import StatusBadge from '../components/StatusBadge';
import ExecutionLogs from '../components/ExecutionLogs';
import TestTable from '../components/TestTable';
import { Play, Square } from 'lucide-react';

export default function TestExecution({ initialSuite = 'all', events = [] }) {
  const [suites, setSuites] = useState([]);
  const [suite, setSuite] = useState(initialSuite);
  const [appVersion, setAppVersion] = useState('modified');
  const [browser, setBrowser] = useState('chrome');
  const [healingEnabled, setHealingEnabled] = useState(true);
  const [headless, setHeadless] = useState(true);

  const [activeRun, setActiveRun] = useState(null);
  const [starting, setStarting] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    setSuite(initialSuite);
  }, [initialSuite]);

  useEffect(() => {
    api.getSuites().then(setSuites).catch(() => {});
    api.getSettings()
      .then((s) => {
        setBrowser(s.browser || 'chrome');
        setHealingEnabled(Boolean(s.healingEnabled));
        setHeadless(Boolean(s.headless));
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    if (!activeRun?.runId) return;
    const isTerminal = ['COMPLETED', 'COMPLETED_WITH_FAILURES', 'STOPPED', 'ERROR'].includes(activeRun.status);
    if (isTerminal) return;

    const timer = setInterval(() => {
      api.getRunStatus(activeRun.runId)
        .then(setActiveRun)
        .catch(() => {});
    }, 1500);
    return () => clearInterval(timer);
  }, [activeRun]);

  const handleStart = async () => {
    setStarting(true);
    setError('');
    try {
      const res = await api.startRun({ suite, appVersion, browser, healingEnabled, headless });
      setActiveRun(res);
    } catch (e) {
      setError(e.message || 'Failed to start execution');
    } finally {
      setStarting(false);
    }
  };

  const handleStop = async () => {
    if (!activeRun?.runId) return;
    try {
      await api.stopRun(activeRun.runId);
    } catch (e) {
      setError(e.message || 'Failed to stop run');
    }
  };

  const isRunning = activeRun && ['QUEUED', 'RUNNING'].includes(activeRun.status);
  const pct = activeRun?.totalTests
    ? Math.min(100, Math.round((activeRun.completedTests / activeRun.totalTests) * 100))
    : 0;

  const runEvents = activeRun?.runId
    ? events.filter((e) => !e.runId || e.runId === activeRun.runId)
    : events.slice(-40);

  return (
    <div className="space-y-6">
      <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
        <h2 className="text-sm font-semibold text-slate-900 mb-4">Launch Configuration</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Suite</label>
            <select
              value={suite}
              onChange={(e) => setSuite(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              {suites.length ? (
                suites.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)
              ) : (
                <option value="all">Full ShopPortal Suite</option>
              )}
            </select>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Target App Version</label>
            <select
              value={appVersion}
              onChange={(e) => setAppVersion(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              <option value="modified">Modified (Broken Locators)</option>
              <option value="original">Original (Baseline)</option>
            </select>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Browser</label>
            <select
              value={browser}
              onChange={(e) => setBrowser(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              <option value="chrome">Chrome</option>
              <option value="edge">Edge</option>
              <option value="firefox">Firefox</option>
            </select>
          </div>

          <div className="flex flex-col justify-end gap-2">
            <label className="inline-flex items-center gap-2 text-sm text-slate-700 cursor-pointer">
              <input
                type="checkbox"
                checked={healingEnabled}
                onChange={(e) => setHealingEnabled(e.target.checked)}
                className="rounded border-slate-300 text-blue-600"
              />
              <span>Self-Healing Enabled</span>
            </label>
            <label className="inline-flex items-center gap-2 text-sm text-slate-700 cursor-pointer">
              <input
                type="checkbox"
                checked={headless}
                onChange={(e) => setHeadless(e.target.checked)}
                className="rounded border-slate-300 text-blue-600"
              />
              <span>Headless Mode</span>
            </label>
          </div>

          <div className="flex items-end gap-2">
            <button
              onClick={handleStart}
              disabled={starting || isRunning}
              className="flex-1 inline-flex items-center justify-center gap-1.5 px-4 py-2 rounded-lg bg-blue-600 text-white text-sm font-medium hover:bg-blue-700 disabled:opacity-50"
            >
              <Play className="w-4 h-4" />
              <span>{starting ? 'Starting...' : 'Run Suite'}</span>
            </button>
            {isRunning && (
              <button
                onClick={handleStop}
                className="inline-flex items-center justify-center gap-1 px-3 py-2 rounded-lg bg-rose-600 text-white text-sm font-medium hover:bg-rose-700"
              >
                <Square className="w-4 h-4" />
                <span>Stop</span>
              </button>
            )}
          </div>
        </div>

        {error && (
          <div className="mt-4 p-3 rounded-lg bg-rose-50 border border-rose-200 text-xs text-rose-800">{error}</div>
        )}
      </div>

      {activeRun && (
        <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-3">
              <span className="font-mono text-sm font-bold text-slate-900">{activeRun.runId}</span>
              <StatusBadge status={activeRun.status} />
            </div>
            <span className="text-xs text-slate-500">
              {activeRun.completedTests} / {activeRun.totalTests} tests completed ({pct}%)
            </span>
          </div>
          <div className="w-full h-2 bg-slate-100 rounded-full overflow-hidden">
            <div
              className="h-full bg-blue-600 transition-all duration-300"
              style={{ width: `${pct}%` }}
            />
          </div>

          {activeRun.summary?.results && (
            <TestTable results={activeRun.summary.results} />
          )}
        </div>
      )}

      <div>
        <h2 className="text-sm font-semibold text-slate-900 mb-2">Live Execution Stream</h2>
        <ExecutionLogs events={runEvents} maxHeight="h-80" />
      </div>
    </div>
  );
}
