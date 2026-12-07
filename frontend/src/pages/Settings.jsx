import { useEffect, useState } from 'react';
import { api } from '../services/api';
import { Save } from 'lucide-react';

export default function Settings() {
  const [settings, setSettings] = useState(null);
  const [saving, setSaving] = useState(false);
  const [savedMsg, setSavedMsg] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    api.getSettings()
      .then(setSettings)
      .catch((e) => setError(e.message || 'Failed to load settings'));
  }, []);

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    setSavedMsg('');
    setError('');
    try {
      const updated = await api.updateSettings(settings);
      setSettings(updated);
      setSavedMsg('Settings saved.');
    } catch (err) {
      setError(err.message || 'Failed to save settings');
    } finally {
      setSaving(false);
    }
  };

  if (!settings) {
    return <div className="text-sm text-slate-500 py-12 text-center">Loading settings...</div>;
  }

  return (
    <form onSubmit={handleSave} className="max-w-3xl space-y-6">
      <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm space-y-4">
        <h2 className="text-sm font-semibold text-slate-900">Execution &amp; Healing Policy</h2>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <label className="flex items-center gap-2.5 text-sm text-slate-800">
            <input
              type="checkbox"
              checked={settings.healingEnabled}
              onChange={(e) => setSettings({ ...settings, healingEnabled: e.target.checked })}
            />
            <span>Enable Deterministic Self-Healing</span>
          </label>

          <label className="flex items-center gap-2.5 text-sm text-slate-800">
            <input
              type="checkbox"
              checked={settings.manualApprovalEnabled}
              onChange={(e) => setSettings({ ...settings, manualApprovalEnabled: e.target.checked })}
            />
            <span>Require Manual Approval (70–84 band)</span>
          </label>

          <label className="flex items-center gap-2.5 text-sm text-slate-800">
            <input
              type="checkbox"
              checked={settings.headless}
              onChange={(e) => setSettings({ ...settings, headless: e.target.checked })}
            />
            <span>Headless Browser</span>
          </label>

          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Default Browser</label>
            <select
              value={settings.browser}
              onChange={(e) => setSettings({ ...settings, browser: e.target.value })}
              className="w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            >
              <option value="chrome">Chrome</option>
              <option value="edge">Edge</option>
              <option value="firefox">Firefox</option>
            </select>
          </div>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 pt-2">
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Auto-Heal Threshold</label>
            <input
              type="number"
              min="50"
              max="100"
              value={settings.autoHealThreshold}
              onChange={(e) => setSettings({ ...settings, autoHealThreshold: Number(e.target.value) })}
              className="w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Manual Approval Min</label>
            <input
              type="number"
              min="30"
              max="95"
              value={settings.manualApprovalThreshold}
              onChange={(e) => setSettings({ ...settings, manualApprovalThreshold: Number(e.target.value) })}
              className="w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Ambiguity Margin</label>
            <input
              type="number"
              min="1"
              max="20"
              value={settings.ambiguityMargin}
              onChange={(e) => setSettings({ ...settings, ambiguityMargin: Number(e.target.value) })}
              className="w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Max Retries (Cap 1)</label>
            <input
              type="number"
              min="0"
              max="1"
              value={settings.maxRetries}
              onChange={(e) => setSettings({ ...settings, maxRetries: Math.min(1, Number(e.target.value)) })}
              className="w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            />
          </div>
        </div>
      </div>

      <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm space-y-3">
        <h2 className="text-sm font-semibold text-slate-900">Similarity Attribute Weights</h2>
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
          {Object.entries(settings.weights || {}).map(([key, val]) => (
            <div key={key}>
              <label className="block text-xs font-medium text-slate-600 mb-1">{key}</label>
              <input
                type="number"
                min="0"
                max="100"
                value={val}
                onChange={(e) =>
                  setSettings({
                    ...settings,
                    weights: { ...settings.weights, [key]: Number(e.target.value) },
                  })
                }
                className="w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
              />
            </div>
          ))}
        </div>
      </div>

      <div className="flex items-center gap-3">
        <button
          type="submit"
          disabled={saving}
          className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-blue-600 text-white text-sm font-medium hover:bg-blue-700 disabled:opacity-50"
        >
          <Save className="w-4 h-4" />
          <span>{saving ? 'Saving...' : 'Save Settings'}</span>
        </button>
        {savedMsg && <span className="text-xs font-medium text-emerald-700">{savedMsg}</span>}
        {error && <span className="text-xs font-medium text-rose-700">{error}</span>}
      </div>
    </form>
  );
}
