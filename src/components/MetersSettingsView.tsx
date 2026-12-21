import { useRef, useState } from 'react';
import { Download, Droplets, Plus, RotateCcw, Trash2, Upload, X, Zap } from 'lucide-react';
import type { AppBackupPayload, Meter, ProviderSlug, UtilityType } from '../types/utility.ts';
import { AppUpdatesCard } from './AppUpdatesCard.tsx';

interface MetersSettingsViewProps {
  meters: Meter[];
  onSaveMeter: (meter: Meter) => Promise<void>;
  onDeleteMeter: (meterId: string) => Promise<void>;
  onExportBackup: () => void;
  onImportBackup: (payload: AppBackupPayload) => Promise<void>;
  onResetDemo: () => Promise<void>;
  onClearAll: () => Promise<void>;
}

const PROVIDER_OPTIONS: { slug: ProviderSlug; label: string; type: UtilityType; unit: 'kWh' | 'm³' }[] = [
  { slug: 'meralco', label: 'Meralco', type: 'electric', unit: 'kWh' },
  { slug: 'maynilad', label: 'Maynilad', type: 'water', unit: 'm³' },
  { slug: 'manila_water', label: 'Manila Water', type: 'water', unit: 'm³' },
  { slug: 'custom', label: 'Custom Electric', type: 'electric', unit: 'kWh' },
];

export function MetersSettingsView({
  meters,
  onSaveMeter,
  onDeleteMeter,
  onExportBackup,
  onImportBackup,
  onResetDemo,
  onClearAll,
}: MetersSettingsViewProps) {
  const [showAdd, setShowAdd] = useState(false);
  const [label, setLabel] = useState('');
  const [providerKey, setProviderKey] = useState<string>('meralco');
  const [cutoffDay, setCutoffDay] = useState('25');
  const [isSubmeter, setIsSubmeter] = useState(false);
  const [hasSewer, setHasSewer] = useState(false);
  const [isLifeline, setIsLifeline] = useState(false);
  const [customRate, setCustomRate] = useState('');
  const [importStatus, setImportStatus] = useState<string | null>(null);
  const fileRef = useRef<HTMLInputElement>(null);

  const selectedProvider = PROVIDER_OPTIONS.find((p) => p.slug === providerKey) ?? PROVIDER_OPTIONS[0];

  async function handleAddMeter(e: React.FormEvent) {
    e.preventDefault();
    if (!label.trim()) return;
    const overrideVal = Number.parseFloat(customRate);
    const meter: Meter = {
      id: `meter-${crypto.randomUUID()}`,
      label: label.trim(),
      providerSlug: selectedProvider.slug,
      utilityType: selectedProvider.type,
      unit: selectedProvider.unit,
      meterType: selectedProvider.type === 'electric' ? 'digital' : 'analog_dial',
      billingCutoffDay: Math.min(28, Math.max(1, Number.parseInt(cutoffDay, 10) || 15)),
      hasSewerConnection: hasSewer,
      isLifelineEligible: isLifeline,
      isSubmeter,
      customRateOverride: Number.isFinite(overrideVal) && overrideVal > 0 ? overrideVal : null,
      createdAt: new Date().toISOString(),
    };
    await onSaveMeter(meter);
    setLabel('');
    setCustomRate('');
    setIsSubmeter(false);
    setHasSewer(false);
    setIsLifeline(false);
    setShowAdd(false);
  }

  async function handleImportFile(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const text = await file.text();
      const parsed = JSON.parse(text) as AppBackupPayload;
      await onImportBackup(parsed);
      setImportStatus('Backup restored.');
    } catch {
      setImportStatus('Invalid Metery JSON backup file.');
    } finally {
      e.target.value = '';
    }
  }

  return (
    <div className="space-y-4 sm:space-y-5">
      {/* In-App Updates First for quick access */}
      <AppUpdatesCard />

      {/* Configured Meters */}
      <section className="rounded-2xl border border-zinc-800/80 bg-[#111114] p-4 sm:p-5">
        <div className="flex items-center justify-between gap-3">
          <h2 className="text-sm font-semibold text-zinc-100">Meters</h2>
          <button
            type="button"
            onClick={() => setShowAdd((v) => !v)}
            className="inline-flex items-center gap-1 rounded-lg border border-zinc-700/80 bg-zinc-900 px-2.5 py-1.5 text-xs font-medium text-zinc-200 transition hover:bg-zinc-800"
          >
            {showAdd ? <X className="h-3.5 w-3.5" /> : <Plus className="h-3.5 w-3.5" />}
            {showAdd ? 'Close' : 'Add'}
          </button>
        </div>

        <div className="mt-3 divide-y divide-zinc-800/60">
          {meters.length === 0 ? (
            <p className="py-4 text-xs text-zinc-500">No meters configured yet.</p>
          ) : (
            meters.map((m) => (
              <div key={m.id} className="flex items-center justify-between gap-3 py-3">
                <div className="flex min-w-0 items-center gap-3">
                  <div
                    className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border ${
                      m.utilityType === 'electric'
                        ? 'border-amber-500/20 bg-amber-500/10 text-amber-400'
                        : 'border-cyan-500/20 bg-cyan-500/10 text-cyan-400'
                    }`}
                  >
                    {m.utilityType === 'electric' ? (
                      <Zap className="h-3.5 w-3.5" />
                    ) : (
                      <Droplets className="h-3.5 w-3.5" />
                    )}
                  </div>
                  <div className="min-w-0">
                    <p className="truncate text-sm font-medium text-zinc-100">{m.label}</p>
                    <p className="truncate text-[11px] text-zinc-500">
                      {m.providerSlug.replace('_', ' ')} · Cutoff {m.billingCutoffDay}
                      {m.isSubmeter ? ' · Submeter' : ''}
                      {m.customRateOverride != null ? ` · ₱${m.customRateOverride.toFixed(2)}/${m.unit}` : ''}
                    </p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => onDeleteMeter(m.id)}
                  className="rounded-md p-1.5 text-zinc-600 transition hover:bg-zinc-800 hover:text-rose-400"
                  title="Delete meter"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            ))
          )}
        </div>

        {/* Collapsible Add Meter Form */}
        {showAdd && (
          <form onSubmit={handleAddMeter} className="mt-3 space-y-3 border-t border-zinc-800/70 pt-4">
            <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
              <input
                type="text"
                placeholder="Label (e.g., 2nd Floor Submeter)"
                value={label}
                onChange={(e) => setLabel(e.target.value)}
                required
                className="w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2 text-xs text-zinc-100 placeholder-zinc-600 outline-none focus:border-zinc-500"
              />
              <select
                value={providerKey}
                onChange={(e) => setProviderKey(e.target.value)}
                className="w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2 text-xs text-zinc-100 outline-none focus:border-zinc-500"
              >
                {PROVIDER_OPTIONS.map((p) => (
                  <option key={p.slug} value={p.slug}>
                    {p.label}
                  </option>
                ))}
              </select>
              <input
                type="number"
                inputMode="numeric"
                min="1"
                max="28"
                placeholder="Cutoff day (1–28)"
                value={cutoffDay}
                onChange={(e) => setCutoffDay(e.target.value)}
                className="w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2 font-mono text-xs text-zinc-100 outline-none focus:border-zinc-500 tabular-nums"
              />
              <input
                type="number"
                inputMode="decimal"
                step="0.01"
                placeholder={`Flat override ₱/${selectedProvider.unit} (optional)`}
                value={customRate}
                onChange={(e) => setCustomRate(e.target.value)}
                className="w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2 font-mono text-xs text-zinc-100 placeholder-zinc-600 outline-none focus:border-zinc-500 tabular-nums"
              />
            </div>

            <div className="flex flex-wrap gap-4 text-xs text-zinc-400">
              <label className="inline-flex cursor-pointer items-center gap-2">
                <input
                  type="checkbox"
                  checked={isSubmeter}
                  onChange={(e) => setIsSubmeter(e.target.checked)}
                  className="h-3.5 w-3.5 rounded accent-emerald-500"
                />
                Sub-meter
              </label>
              {selectedProvider.type === 'water' ? (
                <label className="inline-flex cursor-pointer items-center gap-2">
                  <input
                    type="checkbox"
                    checked={hasSewer}
                    onChange={(e) => setHasSewer(e.target.checked)}
                    className="h-3.5 w-3.5 rounded accent-cyan-400"
                  />
                  Sewer connection
                </label>
              ) : (
                <label className="inline-flex cursor-pointer items-center gap-2">
                  <input
                    type="checkbox"
                    checked={isLifeline}
                    onChange={(e) => setIsLifeline(e.target.checked)}
                    className="h-3.5 w-3.5 rounded accent-amber-400"
                  />
                  Lifeline eligible
                </label>
              )}
            </div>

            <button
              type="submit"
              className="w-full rounded-lg bg-zinc-100 py-2.5 text-xs font-semibold text-zinc-950 transition active:scale-[0.98] hover:bg-white sm:w-auto sm:px-5"
            >
              Save meter
            </button>
          </form>
        )}
      </section>

      {/* Local Backup & Data */}
      <section className="rounded-2xl border border-zinc-800/80 bg-[#111114] p-4 sm:p-5">
        <h3 className="text-sm font-semibold text-zinc-100">Data &amp; Backup</h3>
        <p className="mt-1 text-[11px] text-zinc-500">
          Stored privately on this device. Export JSON anytime to keep a copy.
        </p>

        <div className="mt-3.5 grid grid-cols-2 gap-2 sm:flex sm:flex-wrap">
          <button
            type="button"
            onClick={onExportBackup}
            className="inline-flex items-center justify-center gap-1.5 rounded-xl border border-zinc-700/80 bg-zinc-900 px-3 py-2 text-xs font-medium text-zinc-200 transition active:scale-[0.98] hover:bg-zinc-800"
          >
            <Download className="h-3.5 w-3.5" />
            Export
          </button>

          <input
            ref={fileRef}
            type="file"
            accept="application/json"
            className="hidden"
            onChange={handleImportFile}
          />
          <button
            type="button"
            onClick={() => fileRef.current?.click()}
            className="inline-flex items-center justify-center gap-1.5 rounded-xl border border-zinc-700/80 bg-zinc-900 px-3 py-2 text-xs font-medium text-zinc-200 transition active:scale-[0.98] hover:bg-zinc-800"
          >
            <Upload className="h-3.5 w-3.5" />
            Import
          </button>

          <button
            type="button"
            onClick={onResetDemo}
            className="inline-flex items-center justify-center gap-1.5 rounded-xl border border-zinc-800 bg-zinc-950 px-3 py-2 text-xs font-medium text-zinc-400 transition active:scale-[0.98] hover:text-zinc-200"
          >
            <RotateCcw className="h-3.5 w-3.5" />
            Sample data
          </button>

          <button
            type="button"
            onClick={onClearAll}
            className="inline-flex items-center justify-center gap-1.5 rounded-xl border border-rose-500/25 bg-rose-500/10 px-3 py-2 text-xs font-medium text-rose-300 transition active:scale-[0.98] hover:bg-rose-500/20"
          >
            <Trash2 className="h-3.5 w-3.5" />
            Clear all
          </button>
        </div>

        {importStatus && <p className="mt-3 text-xs text-emerald-400">{importStatus}</p>}
      </section>
    </div>
  );
}
