import { useMemo, useState } from 'react';
import { RotateCcw, SlidersHorizontal } from 'lucide-react';
import { DEFAULT_RATE_SCHEDULES } from '../data/seeds.ts';
import { computeElectricBill, computeWaterBill, formatPHP } from '../lib/billing.ts';
import type { RateSchedule } from '../types/utility.ts';

interface RatesViewProps {
  rateSchedules: RateSchedule[];
  onSaveSchedule: (schedule: RateSchedule) => Promise<void>;
}

export function RatesView({ rateSchedules, onSaveSchedule }: RatesViewProps) {
  const [activeId, setActiveId] = useState<string>(rateSchedules[0]?.id ?? 'meralco');
  const [simUsage, setSimUsage] = useState<number>(200);
  const [simSewer, setSimSewer] = useState<boolean>(false);
  const [simLifeline, setSimLifeline] = useState<boolean>(false);

  const schedule = rateSchedules.find((s) => s.id === activeId) ?? rateSchedules[0];
  const isElectric = schedule?.utilityType === 'electric';

  const breakdown = useMemo(() => {
    if (!schedule) return null;
    return isElectric
      ? computeElectricBill(simUsage, schedule, { isLifelineEligible: simLifeline })
      : computeWaterBill(simUsage, schedule, { hasSewerConnection: simSewer });
  }, [schedule, isElectric, simUsage, simLifeline, simSewer]);

  function handleSelectProvider(id: string) {
    setActiveId(id);
    const next = rateSchedules.find((s) => s.id === id);
    if (next) {
      setSimUsage(next.utilityType === 'electric' ? 200 : 20);
    }
  }

  async function updateComponentRate(compId: string, raw: string) {
    const val = Number.parseFloat(raw);
    if (!schedule || !Number.isFinite(val)) return;
    const updated: RateSchedule = {
      ...schedule,
      sourceType: 'user_override',
      updatedAt: new Date().toISOString(),
      components: schedule.components.map((c) => (c.id === compId ? { ...c, rateValue: val } : c)),
    };
    await onSaveSchedule(updated);
  }

  async function updateBracketRate(bracketId: string, raw: string) {
    const val = Number.parseFloat(raw);
    if (!schedule || !Number.isFinite(val)) return;
    const updated: RateSchedule = {
      ...schedule,
      sourceType: 'user_override',
      updatedAt: new Date().toISOString(),
      brackets: schedule.brackets.map((b) => (b.id === bracketId ? { ...b, rate: val } : b)),
    };
    await onSaveSchedule(updated);
  }

  async function handleResetDefault() {
    if (!schedule) return;
    const def = DEFAULT_RATE_SCHEDULES.find((s) => s.id === schedule.id);
    if (!def) return;
    await onSaveSchedule(JSON.parse(JSON.stringify(def)) as RateSchedule);
  }

  if (!schedule || !breakdown) return null;

  return (
    <div className="space-y-6">
      {/* Provider Tabs */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="inline-flex rounded-xl border border-zinc-800 bg-zinc-950 p-1">
          {rateSchedules.map((s) => {
            const active = s.id === schedule.id;
            return (
              <button
                key={s.id}
                type="button"
                onClick={() => handleSelectProvider(s.id)}
                className={`rounded-lg px-3.5 py-1.5 text-xs font-medium transition ${
                  active ? 'bg-zinc-800 text-zinc-50 shadow-sm' : 'text-zinc-400 hover:text-zinc-200'
                }`}
              >
                {s.providerName}
              </button>
            );
          })}
        </div>

        <div className="flex items-center gap-2">
          <span
            className={`rounded-md border px-2 py-1 text-[11px] font-medium ${
              schedule.sourceType === 'user_override'
                ? 'border-amber-500/30 bg-amber-500/10 text-amber-300'
                : 'border-zinc-800 bg-zinc-900 text-zinc-400'
            }`}
          >
            {schedule.sourceType === 'user_override' ? 'Custom Override' : schedule.effectiveLabel}
          </span>
          {schedule.sourceType === 'user_override' && (
            <button
              type="button"
              onClick={handleResetDefault}
              className="inline-flex items-center gap-1 rounded-lg border border-zinc-800 bg-zinc-900 px-2.5 py-1 text-xs text-zinc-300 transition hover:bg-zinc-800"
            >
              <RotateCcw className="h-3 w-3" />
              Reset
            </button>
          )}
        </div>
      </div>

      {/* Live Bill Simulator */}
      <section className="rounded-2xl border border-zinc-800/80 bg-[#111114] p-5">
        <div className="flex flex-col gap-5 lg:flex-row lg:items-start lg:justify-between">
          <div className="flex-1 space-y-4">
            <div className="flex items-center gap-2 text-xs font-medium text-zinc-400">
              <SlidersHorizontal className="h-3.5 w-3.5" />
              Interactive Bill Simulator
            </div>

            <div>
              <div className="mb-2 flex items-baseline justify-between">
                <span className="font-mono text-2xl font-semibold text-zinc-50 tabular-nums">
                  {simUsage} <span className="text-sm font-normal text-zinc-500">{schedule.unit}</span>
                </span>
                <span className="font-mono text-xs text-zinc-400 tabular-nums">
                  Effective: ₱{breakdown.effectiveRatePerUnit.toFixed(2)}/{schedule.unit}
                </span>
              </div>
              <input
                type="range"
                min={isElectric ? 0 : 0}
                max={isElectric ? 1000 : 80}
                step={isElectric ? 10 : 1}
                value={simUsage}
                onChange={(e) => setSimUsage(Number(e.target.value))}
                className="metery-slider w-full"
              />
              <div className="mt-1.5 flex justify-between font-mono text-[10px] text-zinc-600 tabular-nums">
                <span>0 {schedule.unit}</span>
                <span>{isElectric ? '200' : '20'}</span>
                <span>{isElectric ? '500' : '40'}</span>
                <span>{isElectric ? '1000 kWh' : '80 m³'}</span>
              </div>
            </div>

            <div className="flex flex-wrap gap-3 pt-1">
              {isElectric ? (
                <label className="inline-flex cursor-pointer items-center gap-2 text-xs text-zinc-400">
                  <input
                    type="checkbox"
                    checked={simLifeline}
                    onChange={(e) => setSimLifeline(e.target.checked)}
                    className="h-3.5 w-3.5 rounded border-zinc-700 bg-zinc-900 accent-emerald-500"
                  />
                  Lifeline eligible (≤ 100 kWh)
                </label>
              ) : (
                <label className="inline-flex cursor-pointer items-center gap-2 text-xs text-zinc-400">
                  <input
                    type="checkbox"
                    checked={simSewer}
                    onChange={(e) => setSimSewer(e.target.checked)}
                    className="h-3.5 w-3.5 rounded border-zinc-700 bg-zinc-900 accent-cyan-500"
                  />
                  Connected to public sewer line
                </label>
              )}
            </div>
          </div>

          {/* Breakdown Receipt */}
          <div className="w-full rounded-xl border border-zinc-800 bg-zinc-950/70 p-4 lg:w-96">
            <div className="space-y-2 text-xs">
              {breakdown.lineItems.map((item) => (
                <div key={item.code} className="flex items-start justify-between gap-3">
                  <div className="min-w-0">
                    <p className="text-zinc-300">{item.label}</p>
                    {item.detail && <p className="text-[10px] text-zinc-500">{item.detail}</p>}
                  </div>
                  <span
                    className={`shrink-0 font-mono tabular-nums ${
                      item.amount < 0 ? 'text-emerald-400' : 'text-zinc-200'
                    }`}
                  >
                    {formatPHP(item.amount)}
                  </span>
                </div>
              ))}
            </div>
            <div className="mt-3 flex items-baseline justify-between border-t border-zinc-800 pt-3">
              <span className="text-xs font-medium text-zinc-400">Estimated Total</span>
              <span className="font-mono text-lg font-semibold text-zinc-50 tabular-nums">
                {formatPHP(breakdown.total)}
              </span>
            </div>
          </div>
        </div>
      </section>

      {/* Editable Brackets & Components */}
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        <section className="rounded-2xl border border-zinc-800/80 bg-[#111114] p-5">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-zinc-400">
            {isElectric ? 'Tiered Distribution Rates (₱/kWh)' : 'Progressive Basic Blocks (₱)'}
          </h3>
          <p className="mt-1 text-xs text-zinc-500">
            Edit any value to match your latest printed bill. Changes save automatically to this device.
          </p>
          <div className="mt-4 divide-y divide-zinc-800/60">
            {schedule.brackets.map((b) => (
              <div key={b.id} className="flex items-center justify-between gap-3 py-2.5 text-xs">
                <span className="font-mono text-zinc-300 tabular-nums">
                  {Math.floor(b.minUsage)}–{b.maxUsage === null ? '∞' : Math.floor(b.maxUsage)} {schedule.unit}
                  {b.chargeMode === 'flat_minimum' && (
                    <span className="ml-2 font-sans text-[10px] text-zinc-500">min charge</span>
                  )}
                </span>
                <div className="flex items-center gap-1.5">
                  <span className="text-zinc-500">₱</span>
                  <input
                    type="number"
                    step="0.0001"
                    value={b.rate}
                    onChange={(e) => updateBracketRate(b.id, e.target.value)}
                    className="w-24 rounded-md border border-zinc-800 bg-zinc-950 px-2 py-1 text-right font-mono text-xs text-zinc-100 outline-none focus:border-zinc-500 tabular-nums"
                  />
                </div>
              </div>
            ))}
          </div>
        </section>

        <section className="rounded-2xl border border-zinc-800/80 bg-[#111114] p-5">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-zinc-400">
            Line-Item Charges & Adjustments
          </h3>
          <p className="mt-1 text-xs text-zinc-500">
            Pass-through charges, FCDA, Environmental/Sewerage percentages, and fixed monthly fees.
          </p>
          <div className="mt-4 divide-y divide-zinc-800/60">
            {schedule.components.map((c) => {
              const suffix =
                c.calcMethod === 'pct_of_basic'
                  ? '%'
                  : c.calcMethod === 'fixed_monthly'
                    ? '₱/mo'
                    : `₱/${schedule.unit}`;
              return (
                <div key={c.id} className="flex items-center justify-between gap-3 py-2.5 text-xs">
                  <div className="min-w-0">
                    <p className="truncate text-zinc-200">{c.label}</p>
                    <p className="text-[10px] text-zinc-500">
                      {c.isVatable ? 'VATable' : 'Non-VAT'}
                      {c.conditionFlag === 'has_sewer_connection' ? ' · Sewer only' : ''}
                    </p>
                  </div>
                  <div className="flex shrink-0 items-center gap-1.5">
                    <input
                      type="number"
                      step="0.001"
                      value={c.rateValue}
                      onChange={(e) => updateComponentRate(c.id, e.target.value)}
                      className="w-24 rounded-md border border-zinc-800 bg-zinc-950 px-2 py-1 text-right font-mono text-xs text-zinc-100 outline-none focus:border-zinc-500 tabular-nums"
                    />
                    <span className="w-10 text-right text-[10px] text-zinc-500">{suffix}</span>
                  </div>
                </div>
              );
            })}
          </div>
        </section>
      </div>
    </div>
  );
}
