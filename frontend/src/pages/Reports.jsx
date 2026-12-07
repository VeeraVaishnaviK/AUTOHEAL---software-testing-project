import { useEffect, useState } from 'react';
import { api } from '../services/api';
import StatusBadge from '../components/StatusBadge';
import ReportViewer from '../components/ReportViewer';
import { RefreshCw } from 'lucide-react';

export default function Reports() {
  const [reports, setReports] = useState([]);
  const [selected, setSelected] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = () => {
    setLoading(true);
    setError('');
    api.getReports()
      .then((list) => {
        setReports(list);
        if (list.length > 0 && !selected) {
          setSelected(list[0]);
        }
      })
      .catch((e) => setError(e.message || 'Failed to load reports'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <div className="bg-white rounded-xl border border-slate-200 p-4 shadow-sm h-fit">
        <div className="flex items-center justify-between mb-3">
          <h2 className="text-sm font-semibold text-slate-900">Run History</h2>
          <button
            onClick={load}
            className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-50"
            title="Refresh"
          >
            <RefreshCw className="w-3.5 h-3.5" />
          </button>
        </div>

        {error && <p className="text-xs text-rose-600 mb-2">{error}</p>}
        {loading ? (
          <p className="text-xs text-slate-500 py-6 text-center">Loading reports...</p>
        ) : !reports.length ? (
          <p className="text-xs text-slate-500 py-6 text-center">No reports generated yet.</p>
        ) : (
          <div className="space-y-2 max-h-[34rem] overflow-y-auto">
            {reports.map((r) => (
              <button
                key={r.runId}
                onClick={() => setSelected(r)}
                className={`w-full text-left p-3 rounded-lg border transition-colors ${
                  selected?.runId === r.runId
                    ? 'bg-blue-50 border-blue-300'
                    : 'bg-white border-slate-200 hover:bg-slate-50'
                }`}
              >
                <div className="flex items-center justify-between">
                  <span className="font-mono text-xs font-bold text-slate-900">{r.runId}</span>
                  <StatusBadge status={r.status} />
                </div>
                <div className="text-xs text-slate-500 mt-1 flex justify-between">
                  <span>{r.suiteName} · {r.appVersion}</span>
                  <span>{r.healedPassed} healed</span>
                </div>
              </button>
            ))}
          </div>
        )}
      </div>

      <div className="lg:col-span-2">
        <ReportViewer report={selected} />
      </div>
    </div>
  );
}
