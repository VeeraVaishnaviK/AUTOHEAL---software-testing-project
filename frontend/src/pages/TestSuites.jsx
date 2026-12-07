import { useEffect, useState } from 'react';
import { api } from '../services/api';
import { Play, Tag } from 'lucide-react';

export default function TestSuites({ onRunSuite }) {
  const [suites, setSuites] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    api.getSuites()
      .then(setSuites)
      .catch((e) => setError(e.message || 'Failed to load suites'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="text-sm text-slate-500 py-12 text-center">Loading test suites...</div>;
  if (error) return <div className="bg-rose-50 border border-rose-200 rounded-xl p-4 text-sm text-rose-800">{error}</div>;

  return (
    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
      {suites.map((s) => (
        <div key={s.id} className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm flex flex-col justify-between">
          <div>
            <div className="flex items-start justify-between gap-2">
              <div>
                <h3 className="text-base font-bold text-slate-900">{s.name}</h3>
                <p className="text-xs text-slate-500 font-mono mt-0.5">suite={s.id}</p>
              </div>
              <button
                onClick={() => onRunSuite(s.id)}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-blue-600 text-white text-xs font-medium hover:bg-blue-700"
              >
                <Play className="w-3.5 h-3.5" />
                <span>Execute</span>
              </button>
            </div>

            <div className="flex flex-wrap gap-1.5 mt-3">
              {(s.tags || []).map((t) => (
                <span
                  key={t}
                  className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-slate-100 text-slate-700 text-[11px] font-medium"
                >
                  <Tag className="w-3 h-3" />
                  {t}
                </span>
              ))}
            </div>

            <ul className="mt-4 space-y-1 text-xs text-slate-600 border-t border-slate-100 pt-3">
              {(s.tests || []).map((test) => (
                <li key={test} className="font-mono">• {test}</li>
              ))}
            </ul>
          </div>
        </div>
      ))}
    </div>
  );
}
