import type {
  Appliance,
  BillBreakdown,
  BillLineItem,
  CycleMetrics,
  Meter,
  MeterReading,
  RateSchedule,
  WeeklyBucket,
} from '../types/utility.ts';

export interface BillCalcOptions {
  hasSewerConnection?: boolean;
  isLifelineEligible?: boolean;
  customRateOverride?: number | null;
}

const MS_PER_DAY = 1000 * 60 * 60 * 24;

function round2(n: number): number {
  return Math.round((n + Number.EPSILON) * 100) / 100;
}

export function formatPHP(amount: number): string {
  return new Intl.NumberFormat('en-PH', {
    style: 'currency',
    currency: 'PHP',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(amount);
}

export function formatNumber(n: number, decimals = 1): string {
  return new Intl.NumberFormat('en-PH', {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals,
  }).format(n);
}

export function computeCustomBill(
  usage: number,
  unit: 'kWh' | 'm³',
  ratePerUnit: number,
): BillBreakdown {
  const safeUsage = Math.max(0, usage);
  const total = round2(safeUsage * ratePerUnit);
  return {
    usage: safeUsage,
    unit,
    subtotalVatable: total,
    subtotalNonVatable: 0,
    vatAmount: 0,
    discountAmount: 0,
    total,
    effectiveRatePerUnit: safeUsage > 0 ? total / safeUsage : ratePerUnit,
    lineItems: [
      {
        code: 'custom_flat',
        label: 'Custom Rate Override',
        amount: total,
        detail: `${safeUsage.toFixed(2)} ${unit} × ₱${ratePerUnit.toFixed(4)}`,
        isVatable: false,
      },
    ],
    isCustomOverride: true,
  };
}

export function computeElectricBill(
  usageKwh: number,
  schedule: RateSchedule,
  options: BillCalcOptions = {},
): BillBreakdown {
  const usage = Math.max(0, usageKwh);
  if (options.customRateOverride != null && options.customRateOverride > 0) {
    return computeCustomBill(usage, 'kWh', options.customRateOverride);
  }

  const lineItems: BillLineItem[] = [];
  let vatable = 0;
  let nonVatable = 0;

  // 1. Tiered Distribution Charge (rate steps up with total monthly usage)
  const distBrackets = schedule.brackets
    .filter((b) => b.bracketGroup === 'distribution')
    .sort((a, b) => a.minUsage - b.minUsage);

  let matchedBracket = distBrackets[0];
  for (const b of distBrackets) {
    const withinMin = usage >= b.minUsage;
    const withinMax = b.maxUsage === null || usage <= b.maxUsage;
    if (withinMin && withinMax) {
      matchedBracket = b;
      break;
    }
    if (b.maxUsage === null || usage > b.maxUsage) {
      matchedBracket = b;
    }
  }

  if (matchedBracket) {
    const amount = round2(usage * matchedBracket.rate);
    const tierLabel =
      matchedBracket.maxUsage === null
        ? `> ${Math.floor(matchedBracket.minUsage)} kWh tier`
        : `${Math.floor(matchedBracket.minUsage)}–${Math.floor(matchedBracket.maxUsage)} kWh tier`;
    lineItems.push({
      code: 'distribution',
      label: 'Distribution Charge',
      amount,
      detail: `${usage.toFixed(1)} kWh × ₱${matchedBracket.rate.toFixed(4)} (${tierLabel})`,
      isVatable: true,
    });
    vatable += amount;
  }

  // 2. Pass-through & Fixed Components
  for (const comp of schedule.components) {
    if (comp.conditionFlag === 'non_lifeline' && options.isLifelineEligible && usage <= 100) {
      continue;
    }
    let amount = 0;
    let detail = '';
    if (comp.calcMethod === 'per_unit') {
      amount = round2(usage * comp.rateValue);
      detail = `${usage.toFixed(1)} kWh × ₱${comp.rateValue.toFixed(4)}`;
    } else if (comp.calcMethod === 'fixed_monthly') {
      amount = usage > 0 ? round2(comp.rateValue) : 0;
      detail = 'Fixed monthly';
    }
    if (amount === 0) continue;

    lineItems.push({
      code: comp.code,
      label: comp.label,
      amount,
      detail,
      isVatable: comp.isVatable,
    });

    if (comp.isVatable) {
      vatable += amount;
    } else {
      nonVatable += amount;
    }
  }

  // 3. Optional ERC Lifeline Discount (0-50: 100%, 51-70: 35%, 71-100: 20%)
  let discountAmount = 0;
  if (options.isLifelineEligible && usage > 0 && usage <= 100) {
    const pct = usage <= 50 ? 1.0 : usage <= 70 ? 0.35 : 0.2;
    discountAmount = round2(vatable * pct);
    lineItems.push({
      code: 'lifeline_discount',
      label: `Lifeline Discount (${Math.round(pct * 100)}%)`,
      amount: -discountAmount,
      detail: 'Qualified ≤ 100 kWh',
      isVatable: false,
    });
  }

  const vatableAfterDiscount = Math.max(0, vatable - discountAmount);
  const vatAmount = round2(vatableAfterDiscount * (schedule.vatPercent / 100));
  if (vatAmount > 0) {
    lineItems.push({
      code: 'vat',
      label: `VAT (${schedule.vatPercent}%)`,
      amount: vatAmount,
      detail: `12% of ₱${vatableAfterDiscount.toFixed(2)}`,
      isVatable: false,
    });
  }

  const total = round2(Math.max(0, vatableAfterDiscount + nonVatable + vatAmount));

  return {
    usage,
    unit: 'kWh',
    subtotalVatable: round2(vatableAfterDiscount),
    subtotalNonVatable: round2(nonVatable),
    vatAmount,
    discountAmount,
    total,
    effectiveRatePerUnit: usage > 0 ? total / usage : schedule.headlineRate ?? 0,
    lineItems,
    isCustomOverride: false,
  };
}

export function computeWaterBill(
  usageM3: number,
  schedule: RateSchedule,
  options: BillCalcOptions = {},
): BillBreakdown {
  const usage = Math.max(0, usageM3);
  if (options.customRateOverride != null && options.customRateOverride > 0) {
    return computeCustomBill(usage, 'm³', options.customRateOverride);
  }

  const lineItems: BillLineItem[] = [];
  const basicBrackets = schedule.brackets
    .filter((b) => b.bracketGroup === 'basic')
    .sort((a, b) => a.minUsage - b.minUsage);

  // 1. Progressive block-by-block Basic Charge
  let basicCharge = 0;
  for (const b of basicBrackets) {
    if (b.chargeMode === 'flat_minimum') {
      if (usage > 0 || b.minUsage === 0) {
        basicCharge += b.rate;
      }
    } else if (b.chargeMode === 'per_unit') {
      const lower = b.minUsage - 1;
      if (usage > lower) {
        const upper = b.maxUsage === null ? usage : Math.min(usage, b.maxUsage);
        const unitsInBlock = Math.max(0, upper - lower);
        basicCharge += unitsInBlock * b.rate;
      }
    }
  }
  basicCharge = round2(basicCharge);

  lineItems.push({
    code: 'basic_charge',
    label: 'Basic Charge (Progressive)',
    amount: basicCharge,
    detail: `Tiered across ${usage.toFixed(1)} m³`,
    isVatable: true,
  });

  let vatable = basicCharge;
  let nonVatable = 0;

  // 2. Environmental, Sewerage, FCDA, MSC
  for (const comp of schedule.components) {
    if (comp.conditionFlag === 'has_sewer_connection' && !options.hasSewerConnection) {
      continue;
    }
    let amount = 0;
    let detail = '';
    if (comp.calcMethod === 'pct_of_basic') {
      amount = round2(basicCharge * (comp.rateValue / 100));
      detail = `${comp.rateValue}% of Basic Charge`;
    } else if (comp.calcMethod === 'per_unit') {
      amount = round2(usage * comp.rateValue);
      detail = `${usage.toFixed(1)} m³ × ₱${comp.rateValue.toFixed(2)}`;
    } else if (comp.calcMethod === 'fixed_monthly') {
      amount = usage > 0 ? round2(comp.rateValue) : 0;
      detail = 'Fixed monthly';
    }
    if (amount === 0) continue;

    lineItems.push({
      code: comp.code,
      label: comp.label,
      amount,
      detail,
      isVatable: comp.isVatable,
    });

    if (comp.isVatable) {
      vatable += amount;
    } else {
      nonVatable += amount;
    }
  }

  // 3. VAT (12%)
  const vatAmount = round2(vatable * (schedule.vatPercent / 100));
  lineItems.push({
    code: 'vat',
    label: `VAT (${schedule.vatPercent}%)`,
    amount: vatAmount,
    detail: `${schedule.vatPercent}% of ₱${vatable.toFixed(2)}`,
    isVatable: false,
  });

  const total = round2(Math.max(0, vatable + nonVatable + vatAmount));

  return {
    usage,
    unit: 'm³',
    subtotalVatable: round2(vatable),
    subtotalNonVatable: round2(nonVatable),
    vatAmount,
    discountAmount: 0,
    total,
    effectiveRatePerUnit: usage > 0 ? total / usage : 0,
    lineItems,
    isCustomOverride: false,
  };
}

export function computeBill(
  usage: number,
  meterOrType: Pick<Meter, 'utilityType' | 'hasSewerConnection' | 'isLifelineEligible' | 'customRateOverride'>,
  schedule: RateSchedule,
): BillBreakdown {
  const options: BillCalcOptions = {
    hasSewerConnection: meterOrType.hasSewerConnection,
    isLifelineEligible: meterOrType.isLifelineEligible,
    customRateOverride: meterOrType.customRateOverride,
  };
  return meterOrType.utilityType === 'electric'
    ? computeElectricBill(usage, schedule, options)
    : computeWaterBill(usage, schedule, options);
}

export function computeCycleWindow(cutoffDay: number, referenceDate = new Date()): {
  periodStart: Date;
  periodEnd: Date;
  daysTotal: number;
} {
  const clampedCutoff = Math.min(28, Math.max(1, cutoffDay));
  const y = referenceDate.getFullYear();
  const m = referenceDate.getMonth();
  const d = referenceDate.getDate();

  let periodStart: Date;
  let periodEnd: Date;
  if (d >= clampedCutoff) {
    periodStart = new Date(y, m, clampedCutoff);
    periodEnd = new Date(y, m + 1, clampedCutoff);
  } else {
    periodStart = new Date(y, m - 1, clampedCutoff);
    periodEnd = new Date(y, m, clampedCutoff);
  }

  const daysTotal = Math.max(28, Math.round((periodEnd.getTime() - periodStart.getTime()) / MS_PER_DAY));
  return { periodStart, periodEnd, daysTotal };
}

function shortDate(iso: string): string {
  const d = new Date(iso);
  return d.toLocaleDateString('en-US', { month: 'short', day: 'numeric' });
}

export function computeCycleMetrics(
  meter: Meter,
  readings: MeterReading[],
  schedule: RateSchedule,
  now = new Date(),
): CycleMetrics {
  const sorted = [...readings]
    .filter((r) => r.meterId === meter.id)
    .sort((a, b) => new Date(a.readingDate).getTime() - new Date(b.readingDate).getTime());

  const { periodStart, periodEnd, daysTotal } = computeCycleWindow(meter.billingCutoffDay, now);

  if (sorted.length === 0) {
    const emptyBill = computeBill(0, meter, schedule);
    return {
      meterId: meter.id,
      periodStart,
      periodEnd,
      daysElapsed: 0,
      daysTotal,
      daysRemaining: daysTotal,
      startReading: 0,
      latestReading: 0,
      usageSoFar: 0,
      dailyAvg: 0,
      projectedUsage: 0,
      currentBill: emptyBill,
      projectedBill: emptyBill,
      weeklyDeltaPct: null,
      isSpike: false,
      weeklyBuckets: [],
      readingCountInCycle: 0,
    };
  }

  // Build interval buckets from consecutive readings (most recent 6 intervals)
  const weeklyBuckets: WeeklyBucket[] = [];
  for (let i = 1; i < sorted.length; i++) {
    const prev = sorted[i - 1];
    const curr = sorted[i];
    const delta = Math.max(0, round2(curr.readingValue - prev.readingValue));
    const days = Math.max(
      1,
      Math.round((new Date(curr.readingDate).getTime() - new Date(prev.readingDate).getTime()) / MS_PER_DAY),
    );
    weeklyBuckets.push({
      label: `W${i}`,
      dateLabel: shortDate(curr.readingDate),
      delta,
      dailyAvg: delta / days,
      isLatest: i === sorted.length - 1,
    });
  }

  // Use the oldest reading within the last 35 days as cycle baseline so projections always feel natural
  const startReadingObj = sorted[0];
  const latestReadingObj = sorted[sorted.length - 1];
  const spanDays = Math.max(
    1,
    Math.round(
      (new Date(latestReadingObj.readingDate).getTime() -
        new Date(startReadingObj.readingDate).getTime()) /
        MS_PER_DAY,
    ),
  );

  const usageSoFar = Math.max(0, round2(latestReadingObj.readingValue - startReadingObj.readingValue));
  const dailyAvg = sorted.length > 1 ? usageSoFar / spanDays : 0;
  const projectedUsage = round2(dailyAvg * daysTotal);

  const currentBill = computeBill(usageSoFar, meter, schedule);
  const projectedBill = computeBill(projectedUsage, meter, schedule);

  // Spike check: compare latest interval daily rate vs previous interval daily rate
  let weeklyDeltaPct: number | null = null;
  if (weeklyBuckets.length >= 2) {
    const latest = weeklyBuckets[weeklyBuckets.length - 1];
    const prev = weeklyBuckets[weeklyBuckets.length - 2];
    if (prev.dailyAvg > 0) {
      weeklyDeltaPct = round2(((latest.dailyAvg - prev.dailyAvg) / prev.dailyAvg) * 100);
    }
  }

  const elapsedMs = Math.max(0, now.getTime() - periodStart.getTime());
  const daysElapsed = Math.min(daysTotal, Math.max(1, Math.round(elapsedMs / MS_PER_DAY)));
  const daysRemaining = Math.max(0, Math.round((periodEnd.getTime() - now.getTime()) / MS_PER_DAY));

  return {
    meterId: meter.id,
    periodStart,
    periodEnd,
    daysElapsed,
    daysTotal,
    daysRemaining,
    startReading: startReadingObj.readingValue,
    latestReading: latestReadingObj.readingValue,
    usageSoFar,
    dailyAvg,
    projectedUsage,
    currentBill,
    projectedBill,
    weeklyDeltaPct,
    isSpike: weeklyDeltaPct !== null && weeklyDeltaPct >= 30,
    weeklyBuckets: weeklyBuckets.slice(-6),
    readingCountInCycle: sorted.length,
  };
}

export function computeApplianceMonthlyCost(
  appliance: Appliance,
  effectiveElectricRate: number,
  daysPerMonth = 30,
): { monthlyKwh: number; monthlyCost: number } {
  const monthlyKwh =
    (Math.max(0, appliance.wattage) / 1000) *
    Math.max(0, appliance.avgHoursPerDay) *
    Math.max(1, appliance.quantity) *
    daysPerMonth;
  return {
    monthlyKwh: round2(monthlyKwh),
    monthlyCost: round2(monthlyKwh * effectiveElectricRate),
  };
}
