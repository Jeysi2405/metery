import { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Camera,
  ChevronDown,
  ChevronUp,
  Droplets,
  Plus,
  Trash2,
  TrendingDown,
  TrendingUp,
  Zap,
} from 'lucide-react';
import { formatNumber, formatPHP } from '../lib/billing.ts';
import type { CycleMetrics, Meter, MeterReading, RateSchedule } from '../types/utility.ts';
import { PhotoPreview } from './PhotoPreview.tsx';

interface OverviewViewProps {
  meters: Meter[];
  readings: MeterReading[];
  metricsByMeter: Record<string, CycleMetrics>;
  rateSchedules: RateSchedule[];
  onOpenLog: (meterId?: string) => void;
  onDeleteReading: (reading: MeterReading) => void;
  onGoToMeters: () => void;
}

export function OverviewView({
  meters,
  readings,
  metricsByMeter,
  rateSchedules,
  onOpenLog,
  onDeleteReading,
  onGoToMeters,
}: OverviewViewProps) {
  const [expandedMeterId, setExpandedMeterId] = useState<string | null>(null);

  const summary = useMemo(() => {
    let totalProjected = 0;
    let totalSoFar = 0;
    let electricProjected = 0;
    let waterProjected = 0;
    const spikes: { meter: Meter; pct: number }[] = [];

    for (const meter of meters) {
      const m = metricsByMeter[meter.id];
      if (!m) continue;
      totalProjected += m.projectedBill.total;
      totalSoFar += m.currentBill.total;
      if (meter.utilityType === 'electric') electricProjected += m.projectedBill.total;
      else waterProjected += m.projectedBill.total;
      if (m.isSpike && m.weeklyDeltaPct !== null) {
        spikes.push({ meter, pct: m.weeklyDeltaPct });
      }
    }

    return { totalProjected, totalSoFar, electricProjected, waterProjected, spikes };
  }, [meters, metricsByMeter]);

  if (meters.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-zinc-800 bg-zinc-950/60 px-6 py-20 text-center">
        <div className="mb-4 flex h-12 w-12 items-center justify-center rounded-xl border border-zinc-800 bg-zinc-900 text-zinc-400">
          <Zap className="h-5 w-5" />
        </div>
        <h2 className="text-base font-semibold text-zinc-100">No meters yet</h2>
        <p className="mt-1 max-w-sm text-sm text-zinc-400">
          Add your Meralco, Maynilad, Manila Water, or custom sub-meter to start tracking weekly usage.
        </p>
        <button
          type="button"
          onClick={onGoToMeters}
          className="mt-5 inline-flex items-center gap-2 rounded-lg bg-zinc-100 px-4 py-2 text-sm font-medium text-zinc-950 transition hover:bg-white"
        >
          <Plus className="h-4 w-4" />
          Add your first meter
        </button>
      </div>
    );
  }

  return (
    <div className="space-y-4 sm:space-y-6">
      {/* Combined Projected Bill Hero */}
      <section className="relative overflow-hidden rounded-2xl border border-zinc-800/80 bg-[#111114] p-4 sm:p-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between sm:gap-6">
          <div>
            <p className="text-[11px] font-medium uppercase tracking-wider text-zinc-500 sm:text-xs">
              Projected monthly total
            </p>
            <div className="mt-1 flex items-baseline gap-3 sm:mt-1.5">
              <span className="font-mono text-3xl font-semibold tracking-tight text-zinc-50 tabular-nums sm:text-5xl">
                {formatPHP(summary.totalProjected)}
              </span>
            </div>
            <p className="mt-1.5 text-xs text-zinc-400 sm:mt-2 sm:text-sm">
              Accrued so far:{' '}
              <span className="font-mono font-medium text-zinc-200 tabular-nums">
                {formatPHP(summary.totalSoFar)}
              </span>
            </p>
          </div>

          <div className="grid grid-cols-2 gap-2.5 sm:flex sm:gap-3">
            <div className="flex items-center gap-2 rounded-xl border border-zinc-800 bg-zinc-950/70 px-3 py-2.5 sm:gap-2.5 sm:px-3.5">
              <Zap className="h-4 w-4 shrink-0 text-amber-400" />
              <div className="min-w-0">
                <p className="text-[10px] uppercase tracking-wider text-zinc-500 sm:text-[11px]">Electric</p>
                <p className="truncate font-mono text-xs font-medium text-zinc-100 tabular-nums sm:text-sm">
                  {formatPHP(summary.electricProjected)}
                </p>
              </div>
            </div>
            <div className="flex items-center gap-2 rounded-xl border border-zinc-800 bg-zinc-950/70 px-3 py-2.5 sm:gap-2.5 sm:px-3.5">
              <Droplets className="h-4 w-4 shrink-0 text-cyan-400" />
              <div className="min-w-0">
                <p className="text-[10px] uppercase tracking-wider text-zinc-500 sm:text-[11px]">Water</p>
                <p className="truncate font-mono text-xs font-medium text-zinc-100 tabular-nums sm:text-sm">
                  {formatPHP(summary.waterProjected)}
                </p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Spike / Leak Alerts */}
      {summary.spikes.length > 0 && (
        <div className="space-y-2">
          {summary.spikes.map(({ meter, pct }) => (
            <div
              key={meter.id}
              className="flex items-center gap-3 rounded-xl border border-rose-500/25 bg-rose-500/10 px-4 py-3 text-sm text-rose-200"
            >
              <AlertTriangle className="h-4 w-4 shrink-0 text-rose-400" />
              <div className="min-w-0 flex-1">
                <span className="font-medium text-rose-100">{meter.label}</span> daily usage jumped{' '}
                <span className="font-mono font-semibold text-rose-300 tabular-nums">+{pct.toFixed(0)}%</span>{' '}
                vs. the previous reading interval.
                {meter.utilityType === 'water'
                  ? ' Consider checking for running toilets or minor pipe leaks.'
                  : ' Heavy cooling or appliance usage may push you into a higher tier.'}
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Meter Cards Grid */}
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        {meters.map((meter) => {
          const metrics = metricsByMeter[meter.id];
          const schedule = rateSchedules.find((s) => s.providerSlug === meter.providerSlug);
          const isElectric = meter.utilityType === 'electric';
          const isExpanded = expandedMeterId === meter.id;
          const meterReadings = readings
            .filter((r) => r.meterId === meter.id)
            .sort((a, b) => new Date(b.readingDate).getTime() - new Date(a.readingDate).getTime());

          const maxDelta = Math.max(
            1,
            ...(metrics?.weeklyBuckets.map((b) => b.delta) ?? [1]),
          );

          return (
            <article
              key={meter.id}
              className="flex flex-col rounded-2xl border border-zinc-800/80 bg-[#111114] transition hover:border-zinc-700/80"
            >
              {/* Card Header */}
              <div className="flex items-start justify-between gap-3 p-5 pb-4">
                <div className="flex min-w-0 items-center gap-3">
                  <div
                    className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-xl border ${
                      isElectric
                        ? 'border-amber-500/20 bg-amber-500/10 text-amber-400'
                        : 'border-cyan-500/20 bg-cyan-500/10 text-cyan-400'
                    }`}
                  >
                    {isElectric ? <Zap className="h-4 w-4" /> : <Droplets className="h-4 w-4" />}
                  </div>
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <h3 className="truncate text-sm font-semibold text-zinc-100">{meter.label}</h3>
                      {meter.isSubmeter && (
                        <span className="shrink-0 rounded-md border border-zinc-700 bg-zinc-900 px-1.5 py-0.5 text-[10px] font-medium text-zinc-400">
                          Submeter
                        </span>
                      )}
                    </div>
                    <p className="truncate text-xs text-zinc-500">
                      {meter.customRateOverride != null
                        ? `Custom ₱${meter.customRateOverride.toFixed(2)}/${meter.unit}`
                        : schedule?.providerName ?? 'Custom'}{' '}
                      · Cutoff {meter.billingCutoffDay}
                      {metrics ? ` · ${metrics.daysRemaining}d left` : ''}
                    </p>
                  </div>
                </div>

                <button
                  type="button"
                  onClick={() => onOpenLog(meter.id)}
                  className="inline-flex shrink-0 items-center gap-1.5 rounded-lg border border-zinc-700/80 bg-zinc-900 px-2.5 py-1.5 text-xs font-medium text-zinc-200 transition hover:border-zinc-500 hover:bg-zinc-800 hover:text-white"
                >
                  <Camera className="h-3.5 w-3.5" />
                  Log
                </button>
              </div>

              {/* Main Metric Row */}
              {metrics && metrics.readingCountInCycle > 0 ? (
                <div className="px-5 pb-4">
                  <div className="flex items-end justify-between gap-4">
                    <div>
                      <p className="text-[11px] uppercase tracking-wider text-zinc-500">Projected bill</p>
                      <p className="mt-0.5 font-mono text-2xl font-semibold text-zinc-50 tabular-nums">
                        {formatPHP(metrics.projectedBill.total)}
                      </p>
                    </div>
                    <div className="text-right">
                      <p className="text-[11px] uppercase tracking-wider text-zinc-500">Effective rate</p>
                      <p className="mt-0.5 font-mono text-sm font-medium text-zinc-300 tabular-nums">
                        ₱{metrics.projectedBill.effectiveRatePerUnit.toFixed(2)}/{meter.unit}
                      </p>
                    </div>
                  </div>

                  {/* Stats Strip */}
                  <div className="mt-4 grid grid-cols-3 gap-2 rounded-xl border border-zinc-800/70 bg-zinc-950/60 p-3">
                    <div>
                      <p className="text-[11px] text-zinc-500">Used so far</p>
                      <p className="mt-0.5 font-mono text-xs font-medium text-zinc-200 tabular-nums">
                        {formatNumber(metrics.usageSoFar)} {meter.unit}
                      </p>
                    </div>
                    <div>
                      <p className="text-[11px] text-zinc-500">Daily avg</p>
                      <p className="mt-0.5 font-mono text-xs font-medium text-zinc-200 tabular-nums">
                        {formatNumber(metrics.dailyAvg, isElectric ? 1 : 2)} {meter.unit}
                      </p>
                    </div>
                    <div>
                      <p className="text-[11px] text-zinc-500">Trend</p>
                      {metrics.weeklyDeltaPct === null ? (
                        <p className="mt-0.5 font-mono text-xs text-zinc-500">—</p>
                      ) : (
                        <p
                          className={`mt-0.5 inline-flex items-center gap-0.5 font-mono text-xs font-medium tabular-nums ${
                            metrics.isSpike
                              ? 'text-rose-400'
                              : metrics.weeklyDeltaPct > 0
                                ? 'text-amber-400'
                                : 'text-emerald-400'
                          }`}
                        >
                          {metrics.weeklyDeltaPct > 0 ? (
                            <TrendingUp className="h-3 w-3" />
                          ) : (
                            <TrendingDown className="h-3 w-3" />
                          )}
                          {metrics.weeklyDeltaPct > 0 ? '+' : ''}
                          {metrics.weeklyDeltaPct.toFixed(0)}%
                        </p>
                      )}
                    </div>
                  </div>

                  {/* Minimal Weekly Bars */}
                  {metrics.weeklyBuckets.length > 0 && (
                    <div className="mt-4">
                      <div className="mb-2 flex items-center justify-between text-[11px] text-zinc-500">
                        <span>Weekly consumption ({meter.unit})</span>
                        <span>Latest reading: <strong className="font-mono font-medium text-zinc-300 tabular-nums">{formatNumber(metrics.latestReading)}</strong></span>
                      </div>
                      <div className="flex h-16 items-end gap-2">
                        {metrics.weeklyBuckets.map((bucket) => {
                          const heightPct = Math.max(12, Math.round((bucket.delta / maxDelta) * 100));
                          const barColor = bucket.isLatest
                            ? metrics.isSpike
                              ? 'bg-rose-400'
                              : isElectric
                                ? 'bg-amber-400'
                                : 'bg-cyan-400'
                            : 'bg-zinc-700/80';
                          return (
                            <div key={bucket.label + bucket.dateLabel} className="group flex h-full flex-1 flex-col items-center gap-1">
                              <div className="relative flex w-full flex-1 items-end">
                                <div
                                  className={`w-full rounded-t-md transition-all duration-300 ${barColor}`}
                                  style={{ height: `${heightPct}%` }}
                                  title={`${bucket.dateLabel}: +${bucket.delta} ${meter.unit}`}
                                />
                              </div>
                              <span className="font-mono text-[10px] text-zinc-500 tabular-nums">
                                {formatNumber(bucket.delta, isElectric ? 0 : 1)}
                              </span>
                            </div>
                          );
                        })}
                      </div>
                    </div>
                  )}
                </div>
              ) : (
                <div className="px-5 pb-5 text-xs text-zinc-500">
                  No readings logged yet. Tap <span className="text-zinc-300">Log</span> to record your starting reading.
                </div>
              )}

              {/* Expandable Readings Drawer */}
              <div className="mt-auto border-t border-zinc-800/70">
                <button
                  type="button"
                  onClick={() => setExpandedMeterId(isExpanded ? null : meter.id)}
                  className="flex w-full items-center justify-between px-5 py-2.5 text-xs font-medium text-zinc-400 transition hover:text-zinc-200"
                >
                  <span>History ({meterReadings.length})</span>
                  {isExpanded ? <ChevronUp className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
                </button>

                {isExpanded && (
                  <div className="max-h-56 divide-y divide-zinc-800/60 overflow-y-auto border-t border-zinc-800/60 px-5">
                    {meterReadings.length === 0 ? (
                      <p className="py-3 text-xs text-zinc-500">No readings recorded.</p>
                    ) : (
                      meterReadings.map((r, idx) => {
                        const prev = meterReadings[idx + 1];
                        const delta = prev ? r.readingValue - prev.readingValue : null;
                        return (
                          <div key={r.id} className="flex items-center justify-between gap-3 py-2.5 text-xs">
                            <div className="flex items-center gap-2.5 min-w-0">
                              {r.photoId && <PhotoPreview photoId={r.photoId} />}
                              <div className="min-w-0">
                                <p className="font-mono font-medium text-zinc-200 tabular-nums">
                                  {formatNumber(r.readingValue)} {meter.unit}
                                  {delta !== null && delta >= 0 && (
                                    <span className="ml-2 text-zinc-500">+{formatNumber(delta, isElectric ? 1 : 2)}</span>
                                  )}
                                </p>
                                <p className="truncate text-[11px] text-zinc-500">
                                  {new Date(r.readingDate).toLocaleDateString('en-PH', {
                                    month: 'short',
                                    day: 'numeric',
                                    year: 'numeric',
                                  })}
                                  {r.notes ? ` · ${r.notes}` : ''}
                                </p>
                              </div>
                            </div>
                            <button
                              type="button"
                              onClick={() => onDeleteReading(r)}
                              className="rounded-md p-1 text-zinc-600 transition hover:bg-zinc-800 hover:text-rose-400"
                              title="Delete reading"
                            >
                              <Trash2 className="h-3.5 w-3.5" />
                            </button>
                          </div>
                        );
                      })
                    )}
                  </div>
                )}
              </div>
            </article>
          );
        })}
      </div>
    </div>
  );
}
