import { useEffect, useMemo, useState } from 'react';
import { Gauge, Plus, Sliders, PlugZap, Settings2 } from 'lucide-react';
import { AppliancesView } from './components/AppliancesView.tsx';
import { LogReadingModal } from './components/LogReadingModal.tsx';
import { MetersSettingsView } from './components/MetersSettingsView.tsx';
import { MeteryLogo } from './components/MeteryLogo.tsx';
import { OverviewView } from './components/OverviewView.tsx';
import { RatesView } from './components/RatesView.tsx';
import { computeCycleMetrics } from './lib/billing.ts';
import {
  buildBackupPayload,
  clearAllData,
  importBackupPayload,
  initializeAndLoad,
  removeAppliance,
  removeMeter,
  removeReading,
  saveAppliance,
  saveMeter,
  saveRateSchedule,
  saveReading,
  seedDemoData,
} from './lib/db.ts';
import type {
  AppBackupPayload,
  Appliance,
  CycleMetrics,
  Meter,
  MeterReading,
  RateSchedule,
} from './types/utility.ts';

type TabKey = 'overview' | 'rates' | 'appliances' | 'meters';

export default function App() {
  const [tab, setTab] = useState<TabKey>('overview');
  const [loading, setLoading] = useState(true);
  const [meters, setMeters] = useState<Meter[]>([]);
  const [readings, setReadings] = useState<MeterReading[]>([]);
  const [appliances, setAppliances] = useState<Appliance[]>([]);
  const [rateSchedules, setRateSchedules] = useState<RateSchedule[]>([]);
  const [logOpen, setLogOpen] = useState(false);
  const [logDefaultMeterId, setLogDefaultMeterId] = useState<string | undefined>(undefined);

  useEffect(() => {
    initializeAndLoad().then((data) => {
      setMeters(data.meters);
      setReadings(data.readings);
      setAppliances(data.appliances);
      setRateSchedules(data.rateSchedules);
      setLoading(false);
    });
  }, []);

  const metricsByMeter = useMemo(() => {
    const map: Record<string, CycleMetrics> = {};
    for (const meter of meters) {
      const schedule =
        rateSchedules.find((s) => s.providerSlug === meter.providerSlug) ?? rateSchedules[0];
      if (!schedule) continue;
      map[meter.id] = computeCycleMetrics(meter, readings, schedule);
    }
    return map;
  }, [meters, readings, rateSchedules]);

  const primaryElectric = meters.find((m) => m.utilityType === 'electric' && !m.isSubmeter) ??
    meters.find((m) => m.utilityType === 'electric');
  const primaryElectricMetrics = primaryElectric ? metricsByMeter[primaryElectric.id] : undefined;
  const effectiveElectricRate =
    primaryElectricMetrics && primaryElectricMetrics.projectedBill.effectiveRatePerUnit > 0
      ? primaryElectricMetrics.projectedBill.effectiveRatePerUnit
      : rateSchedules.find((s) => s.utilityType === 'electric')?.headlineRate ?? 15.55;

  function openLogModal(meterId?: string) {
    setLogDefaultMeterId(meterId);
    setLogOpen(true);
  }

  async function handleSaveReading(reading: MeterReading, photoBlob: Blob | null) {
    await saveReading(reading, photoBlob);
    setReadings((prev) => [...prev, reading]);
  }

  async function handleDeleteReading(reading: MeterReading) {
    await removeReading(reading);
    setReadings((prev) => prev.filter((r) => r.id !== reading.id));
  }

  async function handleSaveSchedule(schedule: RateSchedule) {
    await saveRateSchedule(schedule);
    setRateSchedules((prev) => prev.map((s) => (s.id === schedule.id ? schedule : s)));
  }

  async function handleSaveAppliance(appliance: Appliance) {
    await saveAppliance(appliance);
    setAppliances((prev) => [...prev, appliance]);
  }

  async function handleDeleteAppliance(id: string) {
    await removeAppliance(id);
    setAppliances((prev) => prev.filter((a) => a.id !== id));
  }

  async function handleSaveMeter(meter: Meter) {
    await saveMeter(meter);
    setMeters((prev) => [...prev, meter]);
  }

  async function handleDeleteMeter(meterId: string) {
    await removeMeter(meterId, readings);
    setMeters((prev) => prev.filter((m) => m.id !== meterId));
    setReadings((prev) => prev.filter((r) => r.meterId !== meterId));
  }

  function handleExportBackup() {
    const payload = buildBackupPayload({ meters, readings, appliances, rateSchedules });
    const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `metery-backup-${new Date().toISOString().slice(0, 10)}.json`;
    a.click();
    URL.revokeObjectURL(url);
  }

  async function handleImportBackup(payload: AppBackupPayload) {
    const data = await importBackupPayload(payload);
    setMeters(data.meters);
    setReadings(data.readings);
    setAppliances(data.appliances);
    setRateSchedules(data.rateSchedules);
  }

  async function handleResetDemo() {
    const data = await seedDemoData();
    setMeters(data.meters);
    setReadings(data.readings);
    setAppliances(data.appliances);
    setRateSchedules(data.rateSchedules);
  }

  async function handleClearAll() {
    const data = await clearAllData();
    setMeters(data.meters);
    setReadings(data.readings);
    setAppliances(data.appliances);
    setRateSchedules(data.rateSchedules);
  }

  const navItems: { key: TabKey; label: string; icon: typeof Gauge }[] = [
    { key: 'overview', label: 'Overview', icon: Gauge },
    { key: 'rates', label: 'Rates', icon: Sliders },
    { key: 'appliances', label: 'Appliances', icon: PlugZap },
    { key: 'meters', label: 'Settings', icon: Settings2 },
  ];

  return (
    <div className="min-h-dvh bg-[#09090b] text-zinc-100">
      {/* Top Bar */}
      <header
        className="sticky top-0 z-30 border-b border-zinc-800/80 bg-[#09090b]/90 backdrop-blur-md"
        style={{ paddingTop: 'env(safe-area-inset-top, 0px)' }}
      >
        <div className="mx-auto flex h-14 max-w-5xl items-center justify-between gap-3 px-4 sm:px-6">
          <div className="flex min-w-0 items-center gap-6">
            <button
              type="button"
              onClick={() => setTab('overview')}
              className="flex shrink-0 items-center gap-2.5 text-sm font-semibold tracking-tight text-zinc-50"
            >
              <MeteryLogo size={26} />
              <span>Metery</span>
            </button>

            <nav className="hidden items-center gap-1 md:flex">
              {navItems.map((item) => {
                const Icon = item.icon;
                const active = tab === item.key;
                return (
                  <button
                    key={item.key}
                    type="button"
                    onClick={() => setTab(item.key)}
                    className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-medium transition ${
                      active
                        ? 'bg-zinc-800/90 text-zinc-50'
                        : 'text-zinc-400 hover:bg-zinc-900 hover:text-zinc-200'
                    }`}
                  >
                    <Icon className="h-3.5 w-3.5" />
                    {item.label}
                  </button>
                );
              })}
            </nav>
          </div>

          <button
            type="button"
            disabled={meters.length === 0}
            onClick={() => openLogModal()}
            className="inline-flex shrink-0 items-center gap-1.5 whitespace-nowrap rounded-lg bg-zinc-100 px-3 py-1.5 text-xs font-semibold text-zinc-950 transition hover:bg-white disabled:opacity-40"
          >
            <Plus className="h-3.5 w-3.5" />
            Log reading
          </button>
        </div>
      </header>

      {/* Main Content */}
      <main
        className="mx-auto max-w-5xl px-4 pt-4 sm:px-6 sm:pt-6 md:pb-12"
        style={{ paddingBottom: 'calc(5.25rem + env(safe-area-inset-bottom, 0px))' }}
      >
        {loading ? (
          <div className="flex h-60 items-center justify-center text-xs text-zinc-500">
            Loading local data…
          </div>
        ) : tab === 'overview' ? (
          <OverviewView
            meters={meters}
            readings={readings}
            metricsByMeter={metricsByMeter}
            rateSchedules={rateSchedules}
            onOpenLog={openLogModal}
            onDeleteReading={handleDeleteReading}
            onGoToMeters={() => setTab('meters')}
          />
        ) : tab === 'rates' ? (
          <RatesView rateSchedules={rateSchedules} onSaveSchedule={handleSaveSchedule} />
        ) : tab === 'appliances' ? (
          <AppliancesView
            appliances={appliances}
            effectiveElectricRate={effectiveElectricRate}
            projectedElectricTotal={primaryElectricMetrics?.projectedBill.total ?? null}
            onSaveAppliance={handleSaveAppliance}
            onDeleteAppliance={handleDeleteAppliance}
          />
        ) : (
          <MetersSettingsView
            meters={meters}
            onSaveMeter={handleSaveMeter}
            onDeleteMeter={handleDeleteMeter}
            onExportBackup={handleExportBackup}
            onImportBackup={handleImportBackup}
            onResetDemo={handleResetDemo}
            onClearAll={handleClearAll}
          />
        )}
      </main>

      {/* Mobile Bottom Nav */}
      <nav
        className="fixed inset-x-0 bottom-0 z-30 border-t border-zinc-800/80 bg-[#09090b]/95 backdrop-blur-md md:hidden"
        style={{ paddingBottom: 'env(safe-area-inset-bottom, 0px)' }}
      >
        <div className="grid grid-cols-4 px-2 py-1.5">
          {navItems.map((item) => {
            const Icon = item.icon;
            const active = tab === item.key;
            return (
              <button
                key={item.key}
                type="button"
                onClick={() => setTab(item.key)}
                className={`flex flex-col items-center gap-1 rounded-lg py-1.5 text-[10px] font-medium transition ${
                  active ? 'text-zinc-50' : 'text-zinc-500'
                }`}
              >
                <Icon className={`h-4 w-4 ${active ? 'text-cyan-400' : ''}`} />
                {item.label}
              </button>
            );
          })}
        </div>
      </nav>

      {/* Log Reading Modal */}
      <LogReadingModal
        open={logOpen}
        meters={meters}
        readings={readings}
        rateSchedules={rateSchedules}
        defaultMeterId={logDefaultMeterId}
        onClose={() => setLogOpen(false)}
        onSave={handleSaveReading}
      />
    </div>
  );
}
