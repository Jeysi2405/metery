import { useMemo, useState } from 'react';
import { ChevronDown, ChevronUp, RotateCcw, SlidersHorizontal } from 'lucide-react';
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
  const [showEditor, setShowEditor] = useState<boolean>(false);

  const schedule = rateSchedules.find((s) => s.id === activeId) ?? rateSchedules[0];
  const isElectric = schedule?.utilityType === 'electric';
  const presets = isElectric ? [100, 200, 300, 500] : [10, 20, 30, 50];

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
    <div className="space-y-4 sm:space-y-5">
      {/* Provider Segmented Control */}
      <div className="flex flex-wrap items-center justify-between gap-2.5">
        <div className="grid w-full grid-cols-3 rounded-xl border border-zinc-800 bg-zinc-950 p-1 sm:inline-flex sm:w-auto">
          {rateSchedules.map((s) => {
            const active = s.id === schedule.id;
            return (
              <button
                key={s.id}
                type="button"
                onClick={() => handleSelectProvider(s.id)}
                className={`rounded-lg px-2.5 py-1.5 text-xs font-medium transition sm:px-3.5 ${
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
            className={`rounded-md border px-2 py-1 text-[10px] font-medium ${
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
              className="inline-flex items-center gap-1 rounded-lg border border-zinc-800 bg-zinc-900 px-2.5 py-1 text-[11px] text-zinc-300 transition hover:bg-zinc-800"
            >
              <RotateCcw className="h-3 w-3" />
              Reset
            </button>
          )}
        </div>
      </div>

      {/* Bill Simulator */}
      <section className="rounded-2xl border border-zinc-800/80 bg-[#111114] p-4 sm:p-5">
        <div className="flex flex-col gap-5 lg:flex-row lg:items-start lg:justify-between">
          <div className="flex-1 space-y-4">
            <div className="flex items-center justify-between">
              <span className="inline-flex items-center gap-1.5 text-xs font-medium text-zinc-400">
                <SlidersHorizontal className="h-3.5 w-3.5" />
                Bill Simulator
              </span>
              <span className="font-mono text-[11px] text-zinc-400 tabular-nums">
                ₱{breakdown.effectiveRatePerUnit.toFixed(2)}/{schedule.unit}
              </span>
            </div>

            <div>
              <div className="mb-2.5 flex items-baseline justify-between">
                <span className="font-mono text-3xl font-semibold text-zinc-50 tabular-nums">
                  {simUsage}{' '}
                  <span className="text-sm font-normal text-zinc-500">{schedule.unit}</span>
                </span>
                <span className="font-mono text-xl font-semibold text-zinc-100 tabular-nums">
                  {formatPHP(breakdown.total)}
                </span>
              </div>
              <input
                type="range"
                min={0}
                max={isElectric ? 1000 : 80}
                step={isElectric ? 10 : 1}
                value={simUsage}
                onChange={(e) => setSimUsage(Number(e.target.value))}
                className="metery-slider w-full"
              />
            </div>

            {/* Quick Presets */}
            <div className="flex flex-wrap gap-2">
              {presets.map((val) => {
                const selected = simUsage === val;
                return (
                  <button
                    key={val}
                    type="button"
                    onClick={() => setSimUsage(val)}
                    className={`rounded-lg border px-2.5 py-1 font-mono text-[11px] transition tabular-nums ${
                      selected
                        ? 'border-zinc-500 bg-zinc-800 text-white'
                        : 'border-zinc-800 bg-zinc-950 text-zinc-400 hover:border-zinc-700 hover:text-zinc-200'
                    }`}
                  >
                    {val} {schedule.unit}
                  </button>
                );
              })}
            </div>

            <div className="flex flex-wrap gap-3">
              {isElectric ? (
                <label className="inline-flex cursor-pointer items-center gap-2 text-xs text-zinc-400">
                  <input
                    type="checkbox"
                    checked={simLifeline}
                    onChange={(e) => setSimLifeline(e.target.checked)}
                    className="h-3.5 w-3.5 rounded accent-amber-400"
                  />
                  Lifeline eligible (≤ 100 kWh)
                </label>
              ) : (
                <label className="inline-flex cursor-pointer items-center gap-2 text-xs text-zinc-400">
                  <input
                    type="checkbox"
                    checked={simSewer}
                    onChange={(e) => setSimSewer(e.target.checked)}
                    className="h-3.5 w-3.5 rounded accent-cyan-400"
                  />
                  Public sewer connection
                </label>
              )}
            </div>
          </div>

          {/* Receipt Breakdown */}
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
              <span className="font-mono text-base font-semibold text-zinc-50 tabular-nums">
                {formatPHP(breakdown.total)}
              </span>
            </div>
          </div>
        </div>
      </section>

      {/* Collapsible Advanced Rate Editor */}
      <section className="overflow-hidden rounded-2xl border border-zinc-800/80 bg-[#111114]">
        <button
          type="button"
          onClick={() => setShowEditor((v) => !v)}
          className="flex w-full items-center justify-between px-4 py-3.5 text-left transition hover:bg-zinc-900/50 sm:px-5"
        >
          <div>
            <p className="text-xs font-semibold text-zinc-200">Edit tariff rates &amp; charges</p>
            <p className="text-[11px] text-zinc-500">Match exact values from your latest printed bill</p>
          </div>
          {showEditor ? (
            <ChevronUp className="h-4 w-4 text-zinc-500" />
          ) : (
            <ChevronDown className="h-4 w-4 text-zinc-500" />
          )}
        </button>

        {showEditor && (
          <div className="grid grid-cols-1 gap-4 border-t border-zinc-800/80 p-4 sm:p-5 lg:grid-cols-2">
            <div>
              <h3 className="text-[11px] font-semibold uppercase tracking-wider text-zinc-400">
                {isElectric ? 'Distribution Tiers (₱/kWh)' : 'Basic Blocks (₱)'}
              </h3>
              <div className="mt-2 divide-y divide-zinc-800/60">
                {schedule.brackets.map((b) => (
                  <div key={b.id} className="flex items-center justify-between gap-3 py-2 text-xs">
                    <span className="font-mono text-zinc-300 tabular-nums">
                      {Math.floor(b.minUsage)}–{b.maxUsage === null ? '∞' : Math.floor(b.maxUsage)} {schedule.unit}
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
            </div>

            <div>
              <h3 className="text-[11px] font-semibold uppercase tracking-wider text-zinc-400">
                Line-Item Charges
              </h3>
              <div className="mt-2 divide-y divide-zinc-800/60">
                {schedule.components.map((c) => {
                  const suffix =
                    c.calcMethod === 'pct_of_basic'
                      ? '%'
                      : c.calcMethod === 'fixed_monthly'
                        ? '₱/mo'
                        : `₱/${schedule.unit}`;
                  return (
                    <div key={c.id} className="flex items-center justify-between gap-3 py-2 text-xs">
                      <span className="truncate text-zinc-200">{c.label}</span>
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
            </div>
          </div>
        )}
      </section>
    </div>
  );
}
