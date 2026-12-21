export type UtilityType = 'electric' | 'water';
export type UtilityUnit = 'kWh' | 'm³';
export type ProviderSlug = 'meralco' | 'maynilad' | 'manila_water' | 'custom';
export type RateSourceType = 'reference' | 'user_override';
export type MeterType = 'digital' | 'analog_dial';
export type ReadingSource = 'manual' | 'photo_logged' | 'bill_ending';

export type BracketChargeMode = 'per_unit' | 'flat_minimum' | 'tier_rate_all';

export interface RateBracket {
  id: string;
  bracketGroup: 'basic' | 'distribution';
  minUsage: number; // inclusive
  maxUsage: number | null; // null = no upper limit
  chargeMode: BracketChargeMode;
  rate: number; // PHP/unit or flat PHP minimum
}

export type ComponentCalcMethod =
  | 'per_unit'
  | 'fixed_monthly'
  | 'pct_of_basic';

export interface RateComponent {
  id: string;
  code: string;
  label: string;
  calcMethod: ComponentCalcMethod;
  rateValue: number; // PHP/unit, flat PHP, or percentage (e.g. 25 for 25%)
  isVatable: boolean;
  conditionFlag?: 'has_sewer_connection' | 'non_lifeline';
}

export interface RateSchedule {
  id: string;
  providerSlug: ProviderSlug;
  providerName: string;
  utilityType: UtilityType;
  unit: UtilityUnit;
  effectiveLabel: string; // e.g., "Dec 2026 Reference"
  vatPercent: number;
  headlineRate: number | null;
  sourceType: RateSourceType;
  brackets: RateBracket[];
  components: RateComponent[];
  updatedAt: string;
}

export interface Meter {
  id: string;
  label: string;
  providerSlug: ProviderSlug;
  utilityType: UtilityType;
  unit: UtilityUnit;
  meterNumber?: string;
  meterType: MeterType;
  billingCutoffDay: number; // 1-31
  hasSewerConnection: boolean;
  isLifelineEligible: boolean;
  isSubmeter: boolean;
  customRateOverride: number | null; // PHP per unit when overriding or custom provider
  createdAt: string;
}

export interface MeterReading {
  id: string;
  meterId: string;
  readingValue: number;
  readingDate: string; // ISO string
  source: ReadingSource;
  photoId?: string;
  notes?: string;
}

export interface Appliance {
  id: string;
  name: string;
  wattage: number;
  avgHoursPerDay: number;
  quantity: number;
  category?: string;
}

export interface BillLineItem {
  code: string;
  label: string;
  amount: number;
  detail?: string;
  isVatable: boolean;
}

export interface BillBreakdown {
  usage: number;
  unit: UtilityUnit;
  subtotalVatable: number;
  subtotalNonVatable: number;
  vatAmount: number;
  discountAmount: number;
  total: number;
  effectiveRatePerUnit: number;
  lineItems: BillLineItem[];
  isCustomOverride: boolean;
}

export interface WeeklyBucket {
  label: string;
  dateLabel: string;
  delta: number;
  dailyAvg: number;
  isLatest: boolean;
}

export interface CycleMetrics {
  meterId: string;
  periodStart: Date;
  periodEnd: Date;
  daysElapsed: number;
  daysTotal: number;
  daysRemaining: number;
  startReading: number;
  latestReading: number;
  usageSoFar: number;
  dailyAvg: number;
  projectedUsage: number;
  currentBill: BillBreakdown;
  projectedBill: BillBreakdown;
  weeklyDeltaPct: number | null; // positive = increase vs previous interval
  isSpike: boolean; // >= +30%
  weeklyBuckets: WeeklyBucket[];
  readingCountInCycle: number;
}

export interface AppBackupPayload {
  app: 'metery';
  version: 1;
  exportedAt: string;
  meters: Meter[];
  readings: MeterReading[];
  appliances: Appliance[];
  rateSchedules: RateSchedule[];
}
