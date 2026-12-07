import { CheckCircle2, XCircle } from 'lucide-react';

export default function ValidationChecklist({ gates = [] }) {
  if (!gates.length) {
    return <p className="text-xs text-slate-500">No safety gates evaluated (score below threshold).</p>;
  }

  return (
    <div className="space-y-2">
      {gates.map((g, idx) => (
        <div
          key={`${g.gateName}-${idx}`}
          className={`flex items-start gap-2.5 p-2.5 rounded-lg border text-xs ${
            g.passed
              ? 'bg-emerald-50/60 border-emerald-200 text-emerald-900'
              : 'bg-rose-50/70 border-rose-200 text-rose-900'
          }`}
        >
          {g.passed ? (
            <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0 mt-0.5" />
          ) : (
            <XCircle className="w-4 h-4 text-rose-600 shrink-0 mt-0.5" />
          )}
          <div>
            <div className="font-semibold">{g.gateName}</div>
            <div className="text-slate-600 mt-0.5">{g.detail}</div>
          </div>
        </div>
      ))}
    </div>
  );
}
