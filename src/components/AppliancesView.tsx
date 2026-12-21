import { useMemo, useState } from 'react';
import { Plus, Trash2, Zap } from 'lucide-react';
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
  }

  const ratio =
    projectedElectricTotal && projectedElectricTotal > 0
      ? Math.min(100, Math.round((computed.totalCost / projectedElectricTotal) * 100))
      : null;

  return (
    <div className="space-y-6">
      {/* Summary Header */}
      <section className="rounded-2xl border border-zinc-800/80 bg-[#111114] p-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <p className="text-xs font-medium uppercase tracking-wider text-zinc-500">
              Estimated appliance total / month
            </p>
            <p className="mt-1 font-mono text-3xl font-semibold text-zinc-50 tabular-nums">
              {formatPHP(computed.totalCost)}
            </p>
            <p className="mt-1 text-xs text-zinc-400">
              {formatNumber(computed.totalKwh)} kWh/mo at{' '}
              <span className="font-mono text-zinc-200 tabular-nums">
                ₱{effectiveElectricRate.toFixed(2)}/kWh
              </span>{' '}
              (your live effective rate)
            </p>
          </div>

          {projectedElectricTotal !== null && projectedElectricTotal > 0 && (
            <div className="w-full sm:w-64">
              <div className="mb-1.5 flex justify-between text-[11px] text-zinc-400">
                <span>vs. metered projection</span>
                <span className="font-mono tabular-nums">{ratio}% accounted</span>
              </div>
              <div className="h-2 overflow-hidden rounded-full bg-zinc-800">
                <div
                  className="h-full rounded-full bg-amber-400 transition-all duration-300"
                  style={{ width: `${ratio}%` }}
                />
              </div>
              <p className="mt-1 text-[10px] text-zinc-500">
                Metered projection: <span className="font-mono tabular-nums">{formatPHP(projectedElectricTotal)}</span>
              </p>
            </div>
          )}
        </div>
      </section>

      {/* Quick Add Form */}
      <form
        onSubmit={handleAdd}
        className="grid grid-cols-1 gap-2.5 rounded-2xl border border-zinc-800/80 bg-[#111114] p-4 sm:grid-cols-12"
      >
        <input
          type="text"
          placeholder="Appliance name (e.g., Gaming PC)"
          value={name}
          onChange={(e) => setName(e.target.value)}
          required
          className="rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2 text-xs text-zinc-100 placeholder-zinc-600 outline-none focus:border-zinc-500 sm:col-span-5"
        />
        <input
          type="number"
          placeholder="Watts"
          min="1"
          value={wattage}
          onChange={(e) => setWattage(e.target.value)}
          required
          className="rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2 font-mono text-xs text-zinc-100 placeholder-zinc-600 outline-none focus:border-zinc-500 tabular-nums sm:col-span-2"
        />
        <input
          type="number"
          placeholder="Hrs/day"
          min="0.1"
          max="24"
          step="0.5"
          value={hours}
          onChange={(e) => setHours(e.target.value)}
          required
          className="rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2 font-mono text-xs text-zinc-100 placeholder-zinc-600 outline-none focus:border-zinc-500 tabular-nums sm:col-span-2"
        />
        <input
          type="number"
          placeholder="Qty"
          min="1"
          value={qty}
          onChange={(e) => setQty(e.target.value)}
          className="rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2 font-mono text-xs text-zinc-100 placeholder-zinc-600 outline-none focus:border-zinc-500 tabular-nums sm:col-span-1"
        />
        <button
          type="submit"
          className="inline-flex items-center justify-center gap-1.5 rounded-lg bg-zinc-100 px-3 py-2 text-xs font-semibold text-zinc-950 transition hover:bg-white sm:col-span-2"
        >
          <Plus className="h-3.5 w-3.5" />
          Add
        </button>
      </form>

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
              <div
                key={appliance.id}
                className="flex flex-col gap-3 px-5 py-3.5 sm:flex-row sm:items-center sm:justify-between"
              >
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-2">
                    <span className="truncate text-sm font-medium text-zinc-100">
                      {appliance.name}
                    </span>
                    {appliance.quantity > 1 && (
                      <span className="rounded bg-zinc-800 px-1.5 py-0.5 font-mono text-[10px] text-zinc-300">
                        ×{appliance.quantity}
                      </span>
                    )}
                  </div>
                  <p className="mt-0.5 font-mono text-[11px] text-zinc-500 tabular-nums">
                    {appliance.wattage}W · {appliance.avgHoursPerDay}h/day · {formatNumber(monthlyKwh)} kWh/mo · {sharePct}% of total
                  </p>
                </div>

                <div className="flex items-center justify-between gap-4 sm:justify-end">
                  <span className="font-mono text-sm font-semibold text-zinc-100 tabular-nums">
                    {formatPHP(monthlyCost)}
                    <span className="text-[10px] font-normal text-zinc-500">/mo</span>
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
            );
          })
        )}
      </div>
    </div>
  );
}
