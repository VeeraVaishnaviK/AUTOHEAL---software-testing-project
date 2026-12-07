import { useEffect, useState } from 'react';
import { api } from '../services/api';
import StatCard from '../components/StatCard';
import StatusBadge from '../components/StatusBadge';
import {
  Activity,
  CheckCircle2,
  Wrench,
  XCircle,
  Clock,
  RefreshCw,
} from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  Legend,
} from 'recharts';

export default function Dashboard({ onNavigate }) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = () => {
    setLoading(true);
    setError('');
    api.getDashboard()
      .then(setData)
      .catch((e) => setError(e.message || 'Failed to load dashboard'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  if (loading) {
    return <div className="text-sm text-slate-500 py-12 text-center">Loading dashboard metrics...</div>;
  }

  if (error) {
    return (
      <div className="bg-rose-50 border border-rose-200 rounded-xl p-4 text-sm text-rose-800 flex items-center justify-between">
        <span>{error}</span>
        <button onClick={load} className="px-3 py-1 bg-rose-600 text-white rounded-lg text-xs">Retry</button>
      </div>
    );
  }

  const trend = data?.trendSeries || [];
  const recentRuns = data?.recentRuns || [];

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <p className="text-sm text-slate-600">
          Live metrics computed from persisted JSON execution &amp; healing records.
        </p>
        <button
          onClick={load}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-white border border-slate-200 text-xs font-medium text-slate-700 hover:bg-slate-50"
        >
          <RefreshCw className="w-3.5 h-3.5" />
          <span>Refresh</span>
        </button>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
        <StatCard
          title="Total Runs"
          value={data.totalRuns}
          subtitle={`${data.totalTests} test executions`}
          icon={Activity}
          accent="blue"
        />
        <StatCard
          title="Passed"
          value={data.passed}
          subtitle={`Success rate: ${data.successRate}%`}
          icon={CheckCircle2}
          accent="green"
        />
        <StatCard
          title="Healed Passed"
          value={data.healedPassed}
          subtitle={`${data.autoHealedCount} auto-healed steps`}
          icon={Wrench}
          accent="amber"
        />
        <StatCard
          title="Failed"
          value={data.failed}
          subtitle={`${data.rejectedHealings} rejected healings`}
          icon={XCircle}
          accent="red"
        />
        <StatCard
          title="Avg Duration"
          value={`${Math.round((data.avgDurationMs || 0) / 1000)}s`}
          subtitle={`${data.pendingApprovals} pending approvals`}
          icon={Clock}
          accent="slate"
        />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
          <h2 className="text-sm font-semibold text-slate-900 mb-4">
            Run Outcome Trend (Passed vs Healed vs Failed)
          </h2>
          {trend.length === 0 ? (
            <div className="h-64 flex items-center justify-center text-sm text-slate-400">
              No execution history yet. Run a suite to populate trends.
            </div>
          ) : (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={trend}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                  <XAxis dataKey="label" tick={{ fontSize: 11 }} />
                  <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                  <Tooltip />
                  <Legend wrapperStyle={{ fontSize: 12 }} />
                  <Bar dataKey="passed" name="Passed" stackId="a" fill="#16a34a" radius={[0, 0, 0, 0]} />
                  <Bar dataKey="healed" name="Healed Passed" stackId="a" fill="#f59e0b" />
                  <Bar dataKey="failed" name="Failed" stackId="a" fill="#dc2626" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>

        <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-semibold text-slate-900">Recent Runs</h2>
            <button
              onClick={() => onNavigate('reports')}
              className="text-xs font-medium text-blue-600 hover:underline"
            >
              View all
            </button>
          </div>
          {recentRuns.length === 0 ? (
            <p className="text-sm text-slate-400 py-8 text-center">No runs recorded yet.</p>
          ) : (
            <div className="space-y-2.5">
              {recentRuns.map((r) => (
                <div
                  key={r.runId}
                  onClick={() => onNavigate('reports')}
                  className="p-3 rounded-lg border border-slate-200 hover:bg-slate-50 cursor-pointer"
                >
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-slate-900">{r.runId}</span>
                    <StatusBadge status={r.status} />
                  </div>
                  <div className="text-xs text-slate-500 mt-1 flex justify-between">
                    <span>{r.suiteName} ({r.appVersion})</span>
                    <span>{r.passed + r.healedPassed}/{r.totalTests} passed</span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
