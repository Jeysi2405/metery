import assert from 'node:assert/strict';
import { DEFAULT_RATE_SCHEDULES, createSampleMeters, createSampleReadings } from '../src/data/seeds.ts';
import {
  computeApplianceMonthlyCost,
  computeCycleMetrics,
  computeElectricBill,
  computeWaterBill,
} from '../src/lib/billing.ts';

const meralco = DEFAULT_RATE_SCHEDULES.find((s) => s.id === 'meralco')!;
const maynilad = DEFAULT_RATE_SCHEDULES.find((s) => s.id === 'maynilad')!;
const manilaWater = DEFAULT_RATE_SCHEDULES.find((s) => s.id === 'manila_water')!;

// 1. Meralco tier step-up check
const e200 = computeElectricBill(200, meralco);
const e500 = computeElectricBill(500, meralco);
console.log(`Meralco 200 kWh: ₱${e200.total.toFixed(2)} (₱${e200.effectiveRatePerUnit.toFixed(4)}/kWh)`);
console.log(`Meralco 500 kWh: ₱${e500.total.toFixed(2)} (₱${e500.effectiveRatePerUnit.toFixed(4)}/kWh)`);
assert.ok(e500.effectiveRatePerUnit > e200.effectiveRatePerUnit, 'Expected 500 kWh effective rate to exceed 200 kWh tier');

// 2. Meralco lifeline check
const e80Regular = computeElectricBill(80, meralco, { isLifelineEligible: false });
const e80Lifeline = computeElectricBill(80, meralco, { isLifelineEligible: true });
assert.ok(e80Lifeline.total < e80Regular.total, 'Expected lifeline discount to reduce 80 kWh bill');
console.log(`Meralco 80 kWh lifeline: ₱${e80Lifeline.total.toFixed(2)} vs regular ₱${e80Regular.total.toFixed(2)}`);

// 3. Maynilad progressive check + sewerage toggle
const myn10 = computeWaterBill(10, maynilad, { hasSewerConnection: false });
const myn20 = computeWaterBill(20, maynilad, { hasSewerConnection: false });
const myn30 = computeWaterBill(30, maynilad, { hasSewerConnection: false });
const myn20Sewer = computeWaterBill(20, maynilad, { hasSewerConnection: true });
console.log(`Maynilad 10/20/30 m³: ₱${myn10.total.toFixed(2)} / ₱${myn20.total.toFixed(2)} / ₱${myn30.total.toFixed(2)}`);
console.log(`Maynilad 20 m³ w/ sewer: ₱${myn20Sewer.total.toFixed(2)}`);
assert.ok(myn20.total > myn10.total && myn30.total > myn20.total);
assert.ok(myn20Sewer.total > myn20.total);

// 4. Manila Water check
const mw20 = computeWaterBill(20, manilaWater, { hasSewerConnection: false });
console.log(`Manila Water 20 m³: ₱${mw20.total.toFixed(2)}`);
assert.ok(mw20.total > 0);

// 5. Custom override check
const custom = computeElectricBill(100, meralco, { customRateOverride: 14.5 });
assert.equal(custom.total, 1450);

// 6. Spike detection check on sample data
const meters = createSampleMeters();
const readings = createSampleReadings();
const waterMetrics = computeCycleMetrics(meters[1], readings, maynilad);
console.log(`Sample water trend: ${waterMetrics.weeklyDeltaPct}% (spike=${waterMetrics.isSpike})`);
assert.equal(waterMetrics.isSpike, true, 'Sample water meter should trigger spike alert');

// 7. Appliance cost check
const ac = computeApplianceMonthlyCost(
  { id: '1', name: 'AC', wattage: 1000, avgHoursPerDay: 5, quantity: 1 },
  15,
);
assert.equal(ac.monthlyKwh, 150);
assert.equal(ac.monthlyCost, 2250);

console.log('ALL BILLING CHECKS PASSED');
