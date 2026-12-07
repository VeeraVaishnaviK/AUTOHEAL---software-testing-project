import { useEffect, useState } from 'react';
import { api } from '../services/api';
import HealingTable from '../components/HealingTable';
import StatusBadge from '../components/StatusBadge';
import { RefreshCw } from 'lucide-react';

export default function HealingCenter({ onInspect }) {
  const [records, setRecords] = useState([]);
  const [filter, setFilter] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = () => {
    setLoading(true);
    setError('');
    api.getHealings()
      .then(setRecords)
      .catch((e) => setError(e.message || 'Failed to load healing records'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const handleApprove = async (id) => {
    try {
      const updated = await api.approveHealing(id);
      setRecords((prev) => prev.map((r) => (r.id === id ? updated : r)));
    } catch (e) {
      setError(e.message);
    }
  };

  const handleReject = async (id) => {
    try {
      const updated = await api.rejectHealing(id);
      setRecords((prev) => prev.map((r) => (r.id === id ? updated : r)));
    } catch (e) {
      setError(e.message);
    }
  };

  const filtered = filter === 'ALL'
    ? records
    : records.filter((r) => r.decision === filter || r.approvalStatus === filter);

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3 bg-white p-4 rounded-xl border border-slate-200">
        <div className="flex items-center gap-2">
          {['ALL', 'AUTO_HEAL', 'PENDING_MANUAL_APPROVAL', 'REJECTED'].map((f) => (
            <button
              key={f}
              onClick={() => setFilter(f)}
              className={`px-3 py-1.5 rounded-lg text-xs font-medium border ${
                filter === f
                  ? 'bg-blue-600 text-white border-blue-600'
                  : 'bg-white text-slate-700 border-slate-200 hover:bg-slate-50'
              }`}
            >
              {f}
            </button>
          ))}
        </div>
        <button
          onClick={load}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-200 text-xs font-medium text-slate-700 hover:bg-slate-50"
        >
          <RefreshCw className="w-3.5 h-3.5" />
          <span>Refresh</span>
        </button>
      </div>

      {error && (
        <div className="bg-rose-50 border border-rose-200 rounded-xl p-3 text-xs text-rose-800">{error}</div>
      )}

      <div className="bg-white rounded-xl border border-slate-200 p-4 shadow-sm">
        {loading ? (
          <div className="text-sm text-slate-500 py-10 text-center">Loading healing history...</div>
        ) : (
          <HealingTable
            records={filtered}
            onSelect={onInspect}
            onApprove={handleApprove}
            onReject={handleReject}
          />
        )}
      </div>

      {records.some((r) => r.approvalStatus === 'PENDING') && (
        <div className="bg-blue-50 border border-blue-200 rounded-xl p-3 text-xs text-blue-900 flex items-center gap-2">
          <StatusBadge status="PENDING" />
          <span>Items in the 70–84 score band require explicit approval and are never executed silently.</span>
        </div>
      )}
    </div>
  );
}
