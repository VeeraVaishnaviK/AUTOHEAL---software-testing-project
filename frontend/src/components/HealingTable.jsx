import StatusBadge from './StatusBadge';
import { Check, X, ArrowRight } from 'lucide-react';

export default function HealingTable({
  records = [],
  onSelect,
  onApprove,
  onReject,
  selectedId,
}) {
  if (!records.length) {
    return (
      <div className="text-sm text-slate-500 py-10 text-center">
        No healing records yet. Run a suite against the modified app with healing enabled.
      </div>
    );
  }

  return (
    <div className="overflow-x-auto">
      <table className="w-full text-sm text-left">
        <thead className="text-xs uppercase text-slate-500 bg-slate-50 border-b border-slate-200">
          <tr>
            <th className="py-2.5 px-3">Test / Step</th>
            <th className="py-2.5 px-3">Original Locator</th>
            <th className="py-2.5 px-3">Replacement</th>
            <th className="py-2.5 px-3">Score</th>
            <th className="py-2.5 px-3">Decision</th>
            <th className="py-2.5 px-3">Retry</th>
            <th className="py-2.5 px-3 text-right">Actions</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100">
          {records.map((r) => {
            const isPending = r.approvalStatus === 'PENDING';
            const isSelected = selectedId === r.id;
            return (
              <tr
                key={r.id}
                onClick={() => onSelect && onSelect(r)}
                className={`cursor-pointer transition-colors ${
                  isSelected ? 'bg-blue-50/70' : 'hover:bg-slate-50'
                }`}
              >
                <td className="py-2.5 px-3">
                  <div className="font-medium text-slate-900">{r.step}</div>
                  <div className="text-xs text-slate-500">{r.testName}</div>
                </td>
                <td className="py-2.5 px-3">
                  <code className="text-xs bg-slate-100 px-1.5 py-0.5 rounded text-slate-700">
                    {r.originalStrategy}={r.originalLocator}
                  </code>
                </td>
                <td className="py-2.5 px-3">
                  {r.replacementLocator ? (
                    <code className="text-xs bg-amber-50 border border-amber-200 px-1.5 py-0.5 rounded text-amber-900">
                      {r.replacementStrategy}={r.replacementLocator}
                    </code>
                  ) : (
                    <span className="text-xs text-slate-400">—</span>
                  )}
                </td>
                <td className="py-2.5 px-3 font-semibold text-slate-900">
                  {Number(r.score || 0).toFixed(1)}
                </td>
                <td className="py-2.5 px-3">
                  <StatusBadge status={r.decision} />
                </td>
                <td className="py-2.5 px-3">
                  <StatusBadge status={r.retryOutcome} />
                </td>
                <td className="py-2.5 px-3 text-right" onClick={(e) => e.stopPropagation()}>
                  <div className="inline-flex items-center gap-1.5">
                    {isPending && onApprove && (
                      <button
                        onClick={() => onApprove(r.id)}
                        className="p-1.5 rounded-md bg-emerald-50 text-emerald-700 hover:bg-emerald-100"
                        title="Approve"
                      >
                        <Check className="w-3.5 h-3.5" />
                      </button>
                    )}
                    {isPending && onReject && (
                      <button
                        onClick={() => onReject(r.id)}
                        className="p-1.5 rounded-md bg-rose-50 text-rose-700 hover:bg-rose-100"
                        title="Reject"
                      >
                        <X className="w-3.5 h-3.5" />
                      </button>
                    )}
                    {onSelect && (
                      <button
                        onClick={() => onSelect(r)}
                        className="p-1.5 rounded-md text-slate-500 hover:bg-slate-100 hover:text-slate-900"
                        title="Inspect"
                      >
                        <ArrowRight className="w-3.5 h-3.5" />
                      </button>
                    )}
                  </div>
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}
