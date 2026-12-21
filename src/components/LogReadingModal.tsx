import { useEffect, useMemo, useRef, useState } from 'react';
import { Camera, Droplets, X, Zap } from 'lucide-react';
import { computeBill, formatNumber, formatPHP } from '../lib/billing.ts';
import { compressMeterPhoto } from '../lib/image.ts';
import type { Meter, MeterReading, RateSchedule } from '../types/utility.ts';

interface LogReadingModalProps {
  open: boolean;
  meters: Meter[];
  readings: MeterReading[];
  rateSchedules: RateSchedule[];
  defaultMeterId?: string;
  onClose: () => void;
  onSave: (reading: MeterReading, photoBlob: Blob | null) => Promise<void>;
}

function generateId(prefix: string): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return `${prefix}-${crypto.randomUUID()}`;
  }
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
}

function todayDateInput(): string {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

function parseReadingDateIso(dateStr: string): string {
  if (dateStr) {
    const parsed = new Date(`${dateStr}T09:00:00`);
    if (!Number.isNaN(parsed.getTime())) {
      return parsed.toISOString();
    }
  }
  return new Date().toISOString();
}

export function LogReadingModal({
  open,
  meters,
  readings,
  rateSchedules,
  defaultMeterId,
  onClose,
  onSave,
}: LogReadingModalProps) {
  const [meterId, setMeterId] = useState<string>('');
  const [valueStr, setValueStr] = useState('');
  const [dateStr, setDateStr] = useState(todayDateInput());
  const [notes, setNotes] = useState('');
  const [photoBlob, setPhotoBlob] = useState<Blob | null>(null);
  const [photoPreviewUrl, setPhotoPreviewUrl] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const fileRef = useRef<HTMLInputElement>(null);
  const previewUrlRef = useRef<string | null>(null);

  const revokePreview = () => {
    if (previewUrlRef.current) {
      URL.revokeObjectURL(previewUrlRef.current);
      previewUrlRef.current = null;
    }
  };

  useEffect(() => {
    if (open) {
      const validDefault =
        defaultMeterId && meters.some((m) => m.id === defaultMeterId)
          ? defaultMeterId
          : meters[0]?.id ?? '';
      setMeterId(validDefault);
      setValueStr('');
      setDateStr(todayDateInput());
      setNotes('');
      setPhotoBlob(null);
      setSaving(false);
      setError(null);
      revokePreview();
      setPhotoPreviewUrl(null);
      if (fileRef.current) fileRef.current.value = '';
    }
  }, [open, defaultMeterId, meters]);

  useEffect(() => {
    return () => {
      revokePreview();
    };
  }, []);

  const activeMeter = meters.find((m) => m.id === meterId) ?? meters[0];

  const lastReading = useMemo(() => {
    if (!activeMeter) return null;
    const list = readings
      .filter((r) => r.meterId === activeMeter.id)
      .sort((a, b) => new Date(b.readingDate).getTime() - new Date(a.readingDate).getTime());
    return list[0] ?? null;
  }, [activeMeter, readings]);

  const schedule = useMemo(
    () =>
      rateSchedules.find((s) => s.providerSlug === activeMeter?.providerSlug) ??
      rateSchedules[0] ??
      null,
    [rateSchedules, activeMeter],
  );

  const parsedValue = Number.parseFloat(valueStr);
  const isValidNumber = valueStr.trim() !== '' && Number.isFinite(parsedValue) && parsedValue >= 0;
  const delta = isValidNumber && lastReading ? parsedValue - lastReading.readingValue : null;

  const deltaCostPreview = useMemo(() => {
    if (!activeMeter || !schedule || delta === null || delta <= 0) return null;
    try {
      return computeBill(delta, activeMeter, schedule);
    } catch {
      return null;
    }
  }, [activeMeter, schedule, delta]);

  async function handleFileChange(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const compressed = await compressMeterPhoto(file);
      revokePreview();
      const nextUrl = URL.createObjectURL(compressed);
      previewUrlRef.current = nextUrl;
      setPhotoBlob(compressed);
      setPhotoPreviewUrl(nextUrl);
      setError(null);
    } catch {
      setError('Could not process that photo. Try another image.');
    }
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!activeMeter) {
      setError('Add a meter first in Settings.');
      return;
    }
    if (!isValidNumber) {
      setError('Enter a valid meter reading number.');
      return;
    }
    if (lastReading && parsedValue < lastReading.readingValue) {
      setError(
        `Reading cannot be lower than last logged value (${formatNumber(lastReading.readingValue)}).`,
      );
      return;
    }

    setSaving(true);
    setError(null);
    try {
      const photoId = photoBlob ? generateId('photo') : undefined;
      const reading: MeterReading = {
        id: generateId('reading'),
        meterId: activeMeter.id,
        readingValue: parsedValue,
        readingDate: parseReadingDateIso(dateStr),
        source: photoBlob ? 'photo_logged' : 'manual',
        photoId,
        notes: notes.trim() || undefined,
      };
      await onSave(reading, photoBlob);
      onClose();
    } catch (err) {
      const msg = err instanceof Error ? err.message : '';
      setError(msg ? `Failed to save: ${msg}` : 'Failed to save reading locally.');
    } finally {
      setSaving(false);
    }
  }

  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/75 p-0 backdrop-blur-sm sm:items-center sm:p-4"
      onClick={onClose}
    >
      <div
        className="flex max-h-[90dvh] w-full max-w-md flex-col overflow-hidden rounded-t-2xl border border-zinc-800 bg-[#111114] shadow-2xl sm:rounded-2xl"
        style={{ paddingBottom: 'env(safe-area-inset-bottom, 0px)' }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex shrink-0 justify-center pt-2.5 sm:hidden">
          <span className="h-1 w-9 rounded-full bg-zinc-700" />
        </div>
        <div className="flex shrink-0 items-center justify-between border-b border-zinc-800/80 px-5 py-3.5 sm:py-4">
          <h2 className="text-sm font-semibold text-zinc-100">Log Weekly Reading</h2>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-1 text-zinc-500 transition hover:bg-zinc-800 hover:text-zinc-200"
            aria-label="Close modal"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4 overflow-y-auto p-5">
          {meters.length === 0 ? (
            <p className="py-4 text-center text-xs text-zinc-400">
              No meters configured yet. Add one in Settings first.
            </p>
          ) : (
            <>
              {/* Meter Selector Pills */}
              <div className="flex flex-wrap gap-2">
                {meters.map((m) => {
                  const selected = m.id === activeMeter?.id;
                  return (
                    <button
                      key={m.id}
                      type="button"
                      onClick={() => {
                        setMeterId(m.id);
                        setError(null);
                      }}
                      className={`inline-flex items-center gap-1.5 rounded-lg border px-3 py-1.5 text-xs font-medium transition ${
                        selected
                          ? 'border-zinc-500 bg-zinc-800 text-white'
                          : 'border-zinc-800 bg-zinc-950 text-zinc-400 hover:border-zinc-700 hover:text-zinc-200'
                      }`}
                    >
                      {m.utilityType === 'electric' ? (
                        <Zap className="h-3.5 w-3.5 text-amber-400" />
                      ) : (
                        <Droplets className="h-3.5 w-3.5 text-cyan-400" />
                      )}
                      {m.label}
                    </button>
                  );
                })}
              </div>

              {/* Numeric Input */}
              <div>
                <div className="mb-1.5 flex items-center justify-between text-xs">
                  <label htmlFor="meter-reading-input" className="font-medium text-zinc-300">
                    Current meter reading ({activeMeter?.unit})
                  </label>
                  {lastReading && (
                    <span className="text-zinc-500">
                      Last:{' '}
                      <span className="font-mono text-zinc-300 tabular-nums">
                        {formatNumber(lastReading.readingValue)}
                      </span>
                    </span>
                  )}
                </div>
                <input
                  id="meter-reading-input"
                  type="number"
                  inputMode="decimal"
                  step="any"
                  required
                  placeholder={
                    lastReading
                      ? `e.g. ${(lastReading.readingValue + (activeMeter?.utilityType === 'electric' ? 65 : 5)).toFixed(1)}`
                      : '0.0'
                  }
                  value={valueStr}
                  onChange={(e) => setValueStr(e.target.value)}
                  className="w-full rounded-xl border border-zinc-700/80 bg-zinc-950 px-4 py-3 font-mono text-2xl font-semibold text-zinc-50 placeholder-zinc-700 outline-none transition focus:border-zinc-400 tabular-nums"
                />
              </div>

              {/* Live Delta Preview */}
              {delta !== null && delta >= 0 && (
                <div className="flex items-center justify-between gap-2 rounded-xl border border-zinc-800 bg-zinc-950/70 px-3.5 py-2.5 text-xs">
                  <span className="text-zinc-400">
                    Added:{' '}
                    <strong className="font-mono font-semibold text-emerald-400 tabular-nums">
                      +{formatNumber(delta, activeMeter?.utilityType === 'electric' ? 1 : 2)}{' '}
                      {activeMeter?.unit}
                    </strong>
                  </span>
                  {deltaCostPreview && (
                    <span className="text-zinc-400">
                      Est. cost:{' '}
                      <strong className="font-mono font-semibold text-zinc-100 tabular-nums">
                        {formatPHP(deltaCostPreview.total)}
                      </strong>
                    </span>
                  )}
                </div>
              )}

              {/* Photo Capture + Date Row */}
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label htmlFor="reading-date" className="mb-1 block text-xs text-zinc-400">
                    Date
                  </label>
                  <input
                    id="reading-date"
                    type="date"
                    value={dateStr}
                    onChange={(e) => setDateStr(e.target.value)}
                    className="w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2 text-xs text-zinc-200 outline-none focus:border-zinc-600"
                  />
                </div>

                <div>
                  <span className="mb-1 block text-xs text-zinc-400">Meter photo (optional)</span>
                  <input
                    ref={fileRef}
                    type="file"
                    accept="image/*"
                    capture="environment"
                    className="hidden"
                    onChange={handleFileChange}
                  />
                  <button
                    type="button"
                    onClick={() => fileRef.current?.click()}
                    className="flex w-full items-center justify-center gap-2 rounded-lg border border-dashed border-zinc-700 bg-zinc-950 px-3 py-2 text-xs font-medium text-zinc-300 transition hover:border-zinc-500 hover:text-white"
                  >
                    <Camera className="h-3.5 w-3.5" />
                    {photoBlob ? 'Replace photo' : 'Snap / upload'}
                  </button>
                </div>
              </div>

              {photoPreviewUrl && (
                <div className="relative overflow-hidden rounded-xl border border-zinc-800 bg-zinc-950">
                  <img
                    src={photoPreviewUrl}
                    alt="Captured meter"
                    className="h-32 w-full object-cover"
                  />
                  <button
                    type="button"
                    onClick={() => {
                      revokePreview();
                      setPhotoPreviewUrl(null);
                      setPhotoBlob(null);
                      if (fileRef.current) fileRef.current.value = '';
                    }}
                    className="absolute right-2 top-2 rounded-full bg-zinc-900/90 p-1 text-zinc-300 hover:text-white"
                    aria-label="Remove photo"
                  >
                    <X className="h-3.5 w-3.5" />
                  </button>
                </div>
              )}

              {/* Optional Note */}
              <div>
                <input
                  type="text"
                  placeholder="Optional note (e.g., hot week, guests over)"
                  value={notes}
                  onChange={(e) => setNotes(e.target.value)}
                  className="w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2 text-xs text-zinc-200 placeholder-zinc-600 outline-none focus:border-zinc-600"
                />
              </div>
            </>
          )}

          {error && <p className="text-xs text-rose-400">{error}</p>}

          <div className="flex gap-2.5 pt-1">
            <button
              type="button"
              onClick={onClose}
              className="flex-1 rounded-lg border border-zinc-800 bg-zinc-900 px-4 py-2.5 text-xs font-medium text-zinc-300 transition hover:bg-zinc-800"
            >
              Cancel
            </button>
            {meters.length > 0 && (
              <button
                type="submit"
                disabled={saving}
                className="flex-1 rounded-lg bg-zinc-100 px-4 py-2.5 text-xs font-semibold text-zinc-950 transition hover:bg-white disabled:opacity-50"
              >
                {saving ? 'Saving…' : 'Save reading'}
              </button>
            )}
          </div>
        </form>
      </div>
    </div>
  );
}
