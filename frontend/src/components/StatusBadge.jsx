const STYLES = {
  PASSED: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  HEALED_PASSED: 'bg-amber-100 text-amber-800 border-amber-200',
  AUTO_HEAL: 'bg-amber-100 text-amber-800 border-amber-200',
  RETRY_PASSED: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  COMPLETED: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  APPROVED: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  AUTO_APPROVED: 'bg-amber-100 text-amber-800 border-amber-200',
  FAILED: 'bg-rose-100 text-rose-800 border-rose-200',
  REJECTED: 'bg-rose-100 text-rose-800 border-rose-200',
  RETRY_FAILED: 'bg-rose-100 text-rose-800 border-rose-200',
  COMPLETED_WITH_FAILURES: 'bg-rose-100 text-rose-800 border-rose-200',
  ERROR: 'bg-rose-100 text-rose-800 border-rose-200',
  PENDING_MANUAL_APPROVAL: 'bg-blue-100 text-blue-800 border-blue-200',
  PENDING: 'bg-blue-100 text-blue-800 border-blue-200',
  RUNNING: 'bg-blue-100 text-blue-800 border-blue-200',
  QUEUED: 'bg-slate-100 text-slate-700 border-slate-200',
  SKIPPED: 'bg-slate-100 text-slate-700 border-slate-200',
  STOPPED: 'bg-slate-100 text-slate-700 border-slate-200',
};

export default function StatusBadge({ status }) {
  const key = String(status || 'UNKNOWN').toUpperCase();
  const cls = STYLES[key] || 'bg-slate-100 text-slate-700 border-slate-200';
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold border ${cls}`}>
      {status || 'UNKNOWN'}
    </span>
  );
}
