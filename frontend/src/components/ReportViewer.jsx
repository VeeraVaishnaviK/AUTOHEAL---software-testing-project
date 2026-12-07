import StatusBadge from './StatusBadge';
import TestTable from './TestTable';
import { api } from '../services/api';
import { ExternalLink } from 'lucide-react';

export default function ReportViewer({ report }) {
  if (!report) {
    return (
      <div className="bg-white rounded-xl border border-slate-200 p-8 text-center text-sm text-slate-500">
        Select a run from the list to inspect its report.
      </div>
    );
  }

  return (
    <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 pb-4">
        <div>
          <div className="flex items-center gap-2.5">
            <h3 className="text-base font-bold text-slate-900">{report.runId}</h3>
            <StatusBadge status={report.status} />
          </div>
          <p className="text-xs text-slate-500 mt-1">
            Suite: {report.suiteName} · App: {report.appVersion} · Browser: {report.browser} · Healing:{' '}
            {report.healingEnabled ? 'ON' : 'OFF'} · Duration: {report.durationMs} ms
          </p>
        </div>
        <a
          href={api.htmlReportUrl(report.runId)}
          target="_blank"
          rel="noreferrer"
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-blue-600 text-white text-xs font-medium hover:bg-blue-700"
        >
          <span>Open Standalone HTML</span>
          <ExternalLink className="w-3.5 h-3.5" />
        </a>
      </div>

      <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
        <div className="p-3 rounded-lg bg-slate-50 border border-slate-200">
          <div className="text-[11px] text-slate-500">Total</div>
          <div className="text-lg font-bold text-slate-900">{report.totalTests}</div>
        </div>
        <div className="p-3 rounded-lg bg-emerald-50 border border-emerald-200">
          <div className="text-[11px] text-emerald-700">Passed</div>
          <div className="text-lg font-bold text-emerald-800">{report.passed}</div>
        </div>
        <div className="p-3 rounded-lg bg-amber-50 border border-amber-200">
          <div className="text-[11px] text-amber-700">Healed Passed</div>
          <div className="text-lg font-bold text-amber-800">{report.healedPassed}</div>
        </div>
        <div className="p-3 rounded-lg bg-rose-50 border border-rose-200">
          <div className="text-[11px] text-rose-700">Failed</div>
          <div className="text-lg font-bold text-rose-800">{report.failed}</div>
        </div>
        <div className="p-3 rounded-lg bg-slate-50 border border-slate-200">
          <div className="text-[11px] text-slate-500">Skipped</div>
          <div className="text-lg font-bold text-slate-700">{report.skipped}</div>
        </div>
      </div>

      <TestTable results={report.results || []} />
    </div>
  );
}
