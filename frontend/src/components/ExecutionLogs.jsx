const TYPE_COLORS = {
  RUN_STARTED: 'text-blue-400',
  TEST_STARTED: 'text-sky-300',
  STEP_FAILED: 'text-rose-400',
  HEALING_TRIGGERED: 'text-amber-400',
  CANDIDATE_SCORED: 'text-slate-300',
  HEALING_DECISION: 'text-amber-300',
  RETRY_RESULT: 'text-emerald-400',
  TEST_FINISHED: 'text-emerald-300',
  RUN_FINISHED: 'text-blue-300',
  RUN_ERROR: 'text-rose-400',
  STOP_REQUESTED: 'text-orange-400',
  CONNECTED: 'text-slate-400',
};

export default function ExecutionLogs({ events = [], maxHeight = 'h-96' }) {
  return (
    <div className={`bg-slate-950 text-slate-100 rounded-xl border border-slate-800 p-4 font-mono text-xs overflow-y-auto ${maxHeight}`}>
      {!events.length ? (
        <div className="text-slate-500 py-8 text-center">
          Waiting for live execution events...
        </div>
      ) : (
        <div className="space-y-1.5">
          {events.map((ev, idx) => (
            <div key={`${ev.timestamp}-${idx}`} className="flex gap-2 items-start leading-relaxed">
              <span className="text-slate-500 shrink-0">
                {ev.timestamp ? new Date(ev.timestamp).toLocaleTimeString() : ''}
              </span>
              <span className={`font-semibold shrink-0 w-36 ${TYPE_COLORS[ev.type] || 'text-slate-300'}`}>
                [{ev.type}]
              </span>
              <span className="text-slate-200 break-all">{ev.message}</span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
