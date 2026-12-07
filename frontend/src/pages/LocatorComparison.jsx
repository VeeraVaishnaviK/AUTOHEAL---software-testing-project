import { useEffect, useState } from 'react';
import { api } from '../services/api';
import StatusBadge from '../components/StatusBadge';
import ScoreBreakdown from '../components/ScoreBreakdown';
import ValidationChecklist from '../components/ValidationChecklist';
import ScreenshotViewer from '../components/ScreenshotViewer';
import { ArrowRight } from 'lucide-react';

export default function LocatorComparison({ selectedRecord }) {
  const [records, setRecords] = useState([]);
  const [current, setCurrent] = useState(selectedRecord || null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.getHealings()
      .then((list) => {
        setRecords(list);
        if (!selectedRecord && list.length > 0) {
          setCurrent(list[0]);
        }
      })
      .finally(() => setLoading(false));
  }, [selectedRecord]);

  if (loading && !current) {
    return <div className="text-sm text-slate-500 py-12 text-center">Loading healing comparison...</div>;
  }

  if (!records.length && !current) {
    return (
      <div className="bg-white rounded-xl border border-slate-200 p-8 text-center text-sm text-slate-500">
        No healing records available to compare yet.
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="bg-white rounded-xl border border-slate-200 p-4 flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <label className="text-xs font-medium text-slate-600">Select Healing Record:</label>
          <select
            value={current?.id || ''}
            onChange={(e) => {
              const found = records.find((r) => r.id === e.target.value);
              if (found) setCurrent(found);
            }}
            className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs"
          >
            {records.map((r) => (
              <option key={r.id} value={r.id}>
                {r.id} — {r.step} ({Number(r.score || 0).toFixed(1)})
              </option>
            ))}
          </select>
        </div>
        {current && (
          <div className="flex items-center gap-2">
            <StatusBadge status={current.decision} />
            <StatusBadge status={current.retryOutcome} />
          </div>
        )}
      </div>

      {current && (
        <>
          <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
            <div className="flex flex-wrap items-center justify-between gap-4">
              <div>
                <p className="text-xs text-slate-500">{current.testName}</p>
                <h2 className="text-base font-bold text-slate-900">{current.step}</h2>
                <p className="text-xs text-slate-600 mt-1">{current.reason}</p>
              </div>
              <div className="text-right">
                <div className="text-xs text-slate-500">Total Similarity Score</div>
                <div className="text-3xl font-bold text-blue-600">{Number(current.score || 0).toFixed(1)}</div>
              </div>
            </div>

            <div className="mt-4 grid grid-cols-1 md:grid-cols-3 gap-3 items-center bg-slate-50 p-4 rounded-lg border border-slate-200">
              <div>
                <div className="text-[11px] uppercase text-slate-500 font-semibold">Original Locator</div>
                <code className="text-xs text-rose-700 font-mono">
                  {current.originalStrategy}={current.originalLocator}
                </code>
              </div>
              <div className="flex justify-center text-slate-400">
                <ArrowRight className="w-5 h-5" />
              </div>
              <div>
                <div className="text-[11px] uppercase text-slate-500 font-semibold">Replacement Locator</div>
                <code className="text-xs text-emerald-700 font-mono">
                  {current.replacementLocator
                    ? `${current.replacementStrategy}=${current.replacementLocator}`
                    : 'None (Rejected)'}
                </code>
              </div>
            </div>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
            <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
              <h3 className="text-sm font-semibold text-slate-900 mb-3">Per-Attribute Score Breakdown</h3>
              <ScoreBreakdown breakdown={current.breakdown || []} />
            </div>

            <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm space-y-4">
              <div>
                <h3 className="text-sm font-semibold text-slate-900 mb-3">Safety Validation Gates</h3>
                <ValidationChecklist gates={current.gateResults || []} />
              </div>
              {current.candidates?.length > 0 && (
                <div>
                  <h3 className="text-sm font-semibold text-slate-900 mb-2">Top Candidates</h3>
                  <div className="space-y-1.5">
                    {current.candidates.map((c, i) => (
                      <div key={i} className="flex items-center justify-between text-xs p-2 rounded bg-slate-50 border border-slate-200">
                        <span className="font-mono truncate">
                          &lt;{c.tag}&gt; {c.proposedStrategy}={c.proposedLocator}
                        </span>
                        <span className="font-semibold text-slate-800 ml-2">{Number(c.score || 0).toFixed(1)}</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>

            <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
              <h3 className="text-sm font-semibold text-slate-900 mb-3">Failure / Healing Snapshot</h3>
              <ScreenshotViewer fileName={current.screenshotPath} alt={`Screenshot for ${current.step}`} />
              {current.domSnapshotPath && (
                <p className="text-xs text-slate-500 mt-3">
                  DOM Snapshot: <code className="bg-slate-100 px-1.5 py-0.5 rounded">{current.domSnapshotPath}</code>
                </p>
              )}
            </div>
          </div>
        </>
      )}
    </div>
  );
}
