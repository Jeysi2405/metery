import { useMemo, useState } from 'react';
import { Plus, Trash2, X, Zap } from 'lucide-react';
import { computeApplianceMonthlyCost, formatNumber, formatPHP } from '../lib/billing.ts';
import type { Appliance } from '../types/utility.ts';

interface AppliancesViewProps {
  appliances: Appliance[];
  effectiveElectricRate: number;
  projectedElectricTotal: number | null;
  onSaveAppliance: (appliance: Appliance) => Promise<void>;
  onDeleteAppliance: (id: string) => Promise<void>;
}

export function AppliancesView({
  appliances,
  effectiveElectricRate,
  projectedElectricTotal,
  onSaveAppliance,
  onDeleteAppliance,
}: AppliancesViewProps) {
  const [showAdd, setShowAdd] = useState(false);
  const [name, setName] = useState('');
  const [wattage, setWattage] = useState('');
  const [hours, setHours] = useState('');
  const [qty, setQty] = useState('1');

  const computed = useMemo(() => {
    let totalKwh = 0;
    let totalCost = 0;
    const rows = appliances.map((a) => {
      const res = computeApplianceMonthlyCost(a, effectiveElectricRate);
      totalKwh += res.monthlyKwh;
      totalCost += res.monthlyCost;
      return { appliance: a, ...res };
    });
    rows.sort((a, b) => b.monthlyCost - a.monthlyCost);
    return { rows, totalKwh, totalCost };
  }, [appliances, effectiveElectricRate]);

  async function handleAdd(e: React.FormEvent) {
    e.preventDefault();
    const w = Number.parseFloat(wattage);
    const h = Number.parseFloat(hours);
    const q = Math.max(1, Number.parseInt(qty, 10) || 1);
    if (!name.trim() || !Number.isFinite(w) || w <= 0 || !Number.isFinite(h) || h <= 0) return;

    await onSaveAppliance({
      id: `app-${crypto.randomUUID()}`,
      name: name.trim(),
      wattage: Math.round(w),
      avgHoursPerDay: Math.min(24, h),
      quantity: q,
    });
    setName('');
    setWattage('');
    setHours('');
    setQty('1');
    setShowAdd(false);
  }

  const ratio =
    projectedElectricTotal && projectedElectricTotal > 0
      ? Math.min(100, Math.round((computed.totalCost / projectedElectricTotal) * 100))
      : null;

  return (
    <div className="space-y-4 sm:space-y-5">
      {/* Summary Header */}
      <section className="rounded-2xl border border-zinc-800/80 bg-[#111114] p-4 sm:p-5">
        <div className="flex items-start justify-between gap-3">
          <div>
            <p className="text-[11px] font-medium uppercase tracking-wider text-zinc-500">
              Appliances estimate / mo
            </p>
            <p className="mt-1 font-mono text-3xl font-semibold text-zinc-50 tabular-nums">
              {formatPHP(computed.totalCost)}
            </p>
            <p className="mt-1 text-xs text-zinc-400">
              {formatNumber(computed.totalKwh)} kWh at{' '}
              <span className="font-mono text-zinc-200 tabular-nums">
                ₱{effectiveElectricRate.toFixed(2)}/kWh
              </span>
            </p>
          </div>

          <button
            type="button"
            onClick={() => setShowAdd((v) => !v)}
            className="inline-flex shrink-0 items-center gap-1.5 rounded-xl border border-zinc-700/80 bg-zinc-900 px-3 py-2 text-xs font-medium text-zinc-100 transition active:scale-[0.98] hover:border-zinc-500 hover:bg-zinc-800"
          >
            {showAdd ? <X className="h-3.5 w-3.5" /> : <Plus className="h-3.5 w-3.5" />}
            {showAdd ? 'Close' : 'Add'}
          </button>
        </div>

        {projectedElectricTotal !== null && projectedElectricTotal > 0 && (
          <div className="mt-4 border-t border-zinc-800/70 pt-3.5">
            <div className="mb-1.5 flex justify-between text-[11px] text-zinc-400">
              <span>vs. metered projection ({formatPHP(projectedElectricTotal)})</span>
              <span className="font-mono text-zinc-200 tabular-nums">{ratio}%</span>
            </div>
            <div className="h-1.5 overflow-hidden rounded-full bg-zinc-800">
              <div
                className="h-full rounded-full bg-amber-400 transition-all duration-300"
                style={{ width: `${ratio}%` }}
              />
            </div>
          </div>
        )}
      </section>

      {/* Collapsible Quick Add Form */}
      {showAdd && (
        <form
          onSubmit={handleAdd}
          className="space-y-2.5 rounded-2xl border border-zinc-800/80 bg-[#111114] p-4"
        >
          <input
            type="text"
            placeholder="Appliance name (e.g., Gaming PC)"
            value={name}
            onChange={(e) => setName(e.target.value)}
            required
            autoFocus
            className="w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2.5 text-xs text-zinc-100 placeholder-zinc-600 outline-none focus:border-zinc-500"
          />
          <div className="grid grid-cols-3 gap-2">
            <input
              type="number"
              inputMode="numeric"
              placeholder="Watts"
              min="1"
              value={wattage}
              onChange={(e) => setWattage(e.target.value)}
              required
              className="rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2 font-mono text-xs text-zinc-100 placeholder-zinc-600 outline-none focus:border-zinc-500 tabular-nums"
            />
            <input
              type="number"
              inputMode="decimal"
              placeholder="Hrs/day"
              min="0.1"
              max="24"
              step="0.5"
              value={hours}
              onChange={(e) => setHours(e.target.value)}
              required
              className="rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2 font-mono text-xs text-zinc-100 placeholder-zinc-600 outline-none focus:border-zinc-500 tabular-nums"
            />
            <input
              type="number"
              inputMode="numeric"
              placeholder="Qty"
              min="1"
              value={qty}
              onChange={(e) => setQty(e.target.value)}
              className="rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2 font-mono text-xs text-zinc-100 placeholder-zinc-600 outline-none focus:border-zinc-500 tabular-nums"
            />
          </div>
          <button
            type="submit"
            className="w-full rounded-lg bg-zinc-100 py-2.5 text-xs font-semibold text-zinc-950 transition active:scale-[0.98] hover:bg-white"
          >
            Save appliance
          </button>
        </form>
      )}

      {/* Appliance List */}
      <div className="divide-y divide-zinc-800/70 rounded-2xl border border-zinc-800/80 bg-[#111114]">
        {computed.rows.length === 0 ? (
          <div className="flex flex-col items-center justify-center px-6 py-12 text-center text-xs text-zinc-500">
            <Zap className="mb-2 h-5 w-5 text-zinc-700" />
            No appliances added yet.
          </div>
        ) : (
          computed.rows.map(({ appliance, monthlyKwh, monthlyCost }) => {
            const sharePct =
              computed.totalCost > 0 ? Math.round((monthlyCost / computed.totalCost) * 100) : 0;
            return (
              <div key={appliance.id} className="space-y-2 px-4 py-3.5 sm:px-5">
                <div className="flex items-center justify-between gap-3">
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-2">
                      <span className="truncate text-sm font-medium text-zinc-100">
                        {appliance.name}
                      </span>
                      {appliance.quantity > 1 && (
                        <span className="shrink-0 rounded bg-zinc-800 px-1.5 py-0.5 font-mono text-[10px] text-zinc-300">
                          ×{appliance.quantity}
                        </span>
                      )}
                    </div>
                    <p className="mt-0.5 font-mono text-[11px] text-zinc-500 tabular-nums">
                      {appliance.wattage}W · {appliance.avgHoursPerDay}h/day · {formatNumber(monthlyKwh)} kWh
                    </p>
                  </div>

                  <div className="flex shrink-0 items-center gap-2.5">
                    <span className="font-mono text-sm font-semibold text-zinc-100 tabular-nums">
                      {formatPHP(monthlyCost)}
                    </span>
                    <button
                      type="button"
                      onClick={() => onDeleteAppliance(appliance.id)}
                      className="rounded-md p-1.5 text-zinc-600 transition hover:bg-zinc-800 hover:text-rose-400"
                      title="Remove appliance"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </div>
                <div className="h-1 overflow-hidden rounded-full bg-zinc-800/80">
                  <div
                    className="h-full rounded-full bg-amber-400/70"
                    style={{ width: `${Math.max(3, sharePct)}%` }}
                  />
                </div>
              </div>
            );
          })
        )}
      </div>
    </div>
  );
}
