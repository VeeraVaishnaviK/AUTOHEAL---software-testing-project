import { useState } from 'react';
import ExecutionLogs from '../components/ExecutionLogs';
import { Trash2 } from 'lucide-react';

export default function LiveLogs({ events = [], onClear }) {
  const [filter, setFilter] = useState('ALL');

  const types = ['ALL', ...Array.from(new Set(events.map((e) => e.type).filter(Boolean)))];
  const filtered = filter === 'ALL' ? events : events.filter((e) => e.type === filter);

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3 bg-white p-4 rounded-xl border border-slate-200">
        <div className="flex flex-wrap items-center gap-2">
          <span className="text-xs font-medium text-slate-600">Event Filter:</span>
          <select
            value={filter}
            onChange={(e) => setFilter(e.target.value)}
            className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
          >
            {types.map((t) => (
              <option key={t} value={t}>{t}</option>
            ))}
          </select>
          <span className="text-xs text-slate-400">({filtered.length} events)</span>
        </div>
        <button
          onClick={onClear}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-200 text-xs font-medium text-slate-700 hover:bg-slate-50"
        >
          <Trash2 className="w-3.5 h-3.5" />
          <span>Clear</span>
        </button>
      </div>

      <ExecutionLogs events={filtered} maxHeight="h-[34rem]" />
    </div>
  );
}
