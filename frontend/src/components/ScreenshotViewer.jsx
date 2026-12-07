import { api } from '../services/api';
import { ImageOff } from 'lucide-react';

export default function ScreenshotViewer({ fileName, alt = 'Execution screenshot' }) {
  if (!fileName) {
    return (
      <div className="border border-dashed border-slate-300 rounded-lg p-6 text-center text-slate-400 text-xs flex flex-col items-center gap-1.5">
        <ImageOff className="w-5 h-5" />
        <span>No screenshot captured</span>
      </div>
    );
  }

  return (
    <div className="border border-slate-200 rounded-lg overflow-hidden bg-slate-100">
      <a href={api.screenshotUrl(fileName)} target="_blank" rel="noreferrer">
        <img
          src={api.screenshotUrl(fileName)}
          alt={alt}
          className="w-full h-auto max-h-80 object-contain bg-white"
        />
      </a>
      <div className="px-3 py-1.5 text-[11px] text-slate-500 bg-slate-50 border-t border-slate-200 truncate">
        {fileName}
      </div>
    </div>
  );
}
