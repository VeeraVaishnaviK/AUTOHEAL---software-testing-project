import { Menu, Radio } from 'lucide-react';

export default function Header({ title, sseConnected, onMenuClick }) {
  return (
    <header className="h-16 bg-white border-b border-slate-200 px-4 lg:px-6 flex items-center justify-between sticky top-0 z-20">
      <div className="flex items-center gap-3">
        <button
          onClick={onMenuClick}
          className="lg:hidden p-2 rounded-lg text-slate-600 hover:bg-slate-100"
          aria-label="Toggle Menu"
        >
          <Menu className="w-5 h-5" />
        </button>
        <h1 className="text-lg font-semibold text-slate-900">{title}</h1>
      </div>

      <div className="flex items-center gap-3">
        <div
          className={`flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-medium border ${
            sseConnected
              ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
              : 'bg-slate-100 text-slate-600 border-slate-200'
          }`}
        >
          <Radio className={`w-3.5 h-3.5 ${sseConnected ? 'text-emerald-500 animate-pulse' : 'text-slate-400'}`} />
          <span>{sseConnected ? 'SSE Live' : 'SSE Reconnecting'}</span>
        </div>
      </div>
    </header>
  );
}
