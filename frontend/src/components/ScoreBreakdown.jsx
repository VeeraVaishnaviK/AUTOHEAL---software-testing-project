export default function ScoreBreakdown({ breakdown = [] }) {
  if (!breakdown.length) {
    return <p className="text-xs text-slate-500">No attribute breakdown available.</p>;
  }

  return (
    <div className="space-y-2.5">
      {breakdown.map((b) => {
        const pct = b.maxPoints > 0 ? Math.min(100, (b.weightedScore / b.maxPoints) * 100) : 0;
        return (
          <div key={b.attribute} className={`p-2.5 rounded-lg border ${b.excluded ? 'bg-slate-50 border-slate-200 opacity-60' : 'bg-white border-slate-200'}`}>
            <div className="flex items-center justify-between text-xs mb-1">
              <span className="font-semibold text-slate-800 uppercase tracking-wide">{b.attribute}</span>
              <span className="font-mono text-slate-600">
                {b.excluded ? 'Excluded (neutral)' : `${b.weightedScore.toFixed(1)} / ${b.maxPoints.toFixed(1)} pts`}
              </span>
            </div>
            {!b.excluded && (
              <div className="w-full h-1.5 bg-slate-100 rounded-full overflow-hidden mb-1.5">
                <div
                  className={`h-full rounded-full ${pct >= 80 ? 'bg-emerald-500' : pct >= 40 ? 'bg-amber-500' : 'bg-rose-400'}`}
                  style={{ width: `${pct}%` }}
                />
              </div>
            )}
            <div className="grid grid-cols-2 gap-2 text-[11px] text-slate-500">
              <div className="truncate">Orig: <span className="text-slate-700 font-mono">{b.originalValue || '—'}</span></div>
              <div className="truncate">Cand: <span className="text-slate-700 font-mono">{b.candidateValue || '—'}</span></div>
            </div>
          </div>
        );
      })}
    </div>
  );
}
