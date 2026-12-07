import StatusBadge from './StatusBadge';

export default function TestTable({ results = [] }) {
  if (!results.length) {
    return (
      <div className="text-sm text-slate-500 py-8 text-center">
        No test results recorded yet.
      </div>
    );
  }

  return (
    <div className="overflow-x-auto">
      <table className="w-full text-sm text-left">
        <thead className="text-xs uppercase text-slate-500 bg-slate-50 border-b border-slate-200">
          <tr>
            <th className="py-2.5 px-3">Test Case</th>
            <th className="py-2.5 px-3">Outcome</th>
            <th className="py-2.5 px-3">Duration</th>
            <th className="py-2.5 px-3">Healings</th>
            <th className="py-2.5 px-3">Error</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100">
          {results.map((r, idx) => (
            <tr key={`${r.testName}-${idx}`} className="hover:bg-slate-50">
              <td className="py-2.5 px-3 font-medium text-slate-900">{r.testName}</td>
              <td className="py-2.5 px-3"><StatusBadge status={r.outcome} /></td>
              <td className="py-2.5 px-3 text-slate-600">{r.durationMs} ms</td>
              <td className="py-2.5 px-3 text-slate-600">{r.healingRecordIds?.length || 0}</td>
              <td className="py-2.5 px-3 text-xs text-rose-600 max-w-xs truncate" title={r.errorMessage || ''}>
                {r.errorMessage || '—'}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
