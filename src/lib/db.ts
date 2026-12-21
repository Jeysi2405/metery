import {
  DEFAULT_RATE_SCHEDULES,
  cloneSchedules,
  createSampleAppliances,
  createSampleMeters,
  createSampleReadings,
} from '../data/seeds.ts';
import type {
  AppBackupPayload,
  Appliance,
  Meter,
  MeterReading,
  RateSchedule,
} from '../types/utility.ts';

const DB_NAME = 'metery-local-db';
const DB_VERSION = 1;

const STORES = {
  meters: 'meters',
  readings: 'readings',
  appliances: 'appliances',
  rateSchedules: 'rateSchedules',
  photos: 'photos',
  meta: 'meta',
} as const;

type StoreName = (typeof STORES)[keyof typeof STORES];

function openDB(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORES.meters)) {
        db.createObjectStore(STORES.meters, { keyPath: 'id' });
      }
      if (!db.objectStoreNames.contains(STORES.readings)) {
        db.createObjectStore(STORES.readings, { keyPath: 'id' });
      }
      if (!db.objectStoreNames.contains(STORES.appliances)) {
        db.createObjectStore(STORES.appliances, { keyPath: 'id' });
      }
      if (!db.objectStoreNames.contains(STORES.rateSchedules)) {
        db.createObjectStore(STORES.rateSchedules, { keyPath: 'id' });
      }
      if (!db.objectStoreNames.contains(STORES.photos)) {
        db.createObjectStore(STORES.photos);
      }
      if (!db.objectStoreNames.contains(STORES.meta)) {
        db.createObjectStore(STORES.meta);
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

function txPromise<T>(
  storeName: StoreName,
  mode: IDBTransactionMode,
  fn: (store: IDBObjectStore) => IDBRequest<T>,
): Promise<T> {
  return openDB().then(
    (db) =>
      new Promise<T>((resolve, reject) => {
        const tx = db.transaction(storeName, mode);
        const store = tx.objectStore(storeName);
        const req = fn(store);
        req.onsuccess = () => resolve(req.result);
        req.onerror = () => reject(req.error);
        tx.oncomplete = () => db.close();
        tx.onerror = () => {
          db.close();
          reject(tx.error);
        };
      }),
  );
}

export interface HydratedState {
  meters: Meter[];
  readings: MeterReading[];
  appliances: Appliance[];
  rateSchedules: RateSchedule[];
}

export async function getAll<T>(storeName: StoreName): Promise<T[]> {
  return txPromise<T[]>(storeName, 'readonly', (s) => s.getAll() as IDBRequest<T[]>);
}

export async function putItem<T>(storeName: StoreName, value: T, key?: IDBValidKey): Promise<void> {
  await txPromise(storeName, 'readwrite', (s) => (key !== undefined ? s.put(value, key) : s.put(value)));
}

export async function deleteItem(storeName: StoreName, key: IDBValidKey): Promise<void> {
  await txPromise(storeName, 'readwrite', (s) => s.delete(key));
}

export async function clearStore(storeName: StoreName): Promise<void> {
  await txPromise(storeName, 'readwrite', (s) => s.clear());
}

export async function savePhoto(photoId: string, blob: Blob): Promise<void> {
  await putItem(STORES.photos, blob, photoId);
}

export async function getPhoto(photoId: string): Promise<Blob | undefined> {
  return txPromise<Blob | undefined>(STORES.photos, 'readonly', (s) => s.get(photoId));
}

export async function deletePhoto(photoId: string): Promise<void> {
  await deleteItem(STORES.photos, photoId);
}

export async function seedDemoData(): Promise<HydratedState> {
  const meters = createSampleMeters();
  const readings = createSampleReadings();
  const appliances = createSampleAppliances();
  const rateSchedules = cloneSchedules(DEFAULT_RATE_SCHEDULES);

  await Promise.all([
    clearStore(STORES.meters),
    clearStore(STORES.readings),
    clearStore(STORES.appliances),
    clearStore(STORES.rateSchedules),
    clearStore(STORES.photos),
  ]);

  for (const m of meters) await putItem(STORES.meters, m);
  for (const r of readings) await putItem(STORES.readings, r);
  for (const a of appliances) await putItem(STORES.appliances, a);
  for (const rs of rateSchedules) await putItem(STORES.rateSchedules, rs);
  await putItem(STORES.meta, true, 'initialized');

  return { meters, readings, appliances, rateSchedules };
}

export async function clearAllData(): Promise<HydratedState> {
  const rateSchedules = cloneSchedules(DEFAULT_RATE_SCHEDULES);
  await Promise.all([
    clearStore(STORES.meters),
    clearStore(STORES.readings),
    clearStore(STORES.appliances),
    clearStore(STORES.rateSchedules),
    clearStore(STORES.photos),
  ]);
  for (const rs of rateSchedules) await putItem(STORES.rateSchedules, rs);
  await putItem(STORES.meta, true, 'initialized');
  return { meters: [], readings: [], appliances: [], rateSchedules };
}

export async function initializeAndLoad(): Promise<HydratedState> {
  const initialized = await txPromise<boolean | undefined>(STORES.meta, 'readonly', (s) =>
    s.get('initialized'),
  );
  if (!initialized) {
    return seedDemoData();
  }
  const [meters, readings, appliances, rateSchedules] = await Promise.all([
    getAll<Meter>(STORES.meters),
    getAll<MeterReading>(STORES.readings),
    getAll<Appliance>(STORES.appliances),
    getAll<RateSchedule>(STORES.rateSchedules),
  ]);
  return {
    meters,
    readings,
    appliances,
    rateSchedules: rateSchedules.length > 0 ? rateSchedules : cloneSchedules(DEFAULT_RATE_SCHEDULES),
  };
}

export async function saveMeter(meter: Meter): Promise<void> {
  await putItem(STORES.meters, meter);
}

export async function removeMeter(meterId: string, readings: MeterReading[]): Promise<void> {
  await deleteItem(STORES.meters, meterId);
  const toRemove = readings.filter((r) => r.meterId === meterId);
  for (const r of toRemove) {
    await deleteItem(STORES.readings, r.id);
    if (r.photoId) await deletePhoto(r.photoId);
  }
}

export async function saveReading(reading: MeterReading, photoBlob?: Blob | null): Promise<void> {
  if (photoBlob && reading.photoId) {
    await savePhoto(reading.photoId, photoBlob);
  }
  await putItem(STORES.readings, reading);
}

export async function removeReading(reading: MeterReading): Promise<void> {
  await deleteItem(STORES.readings, reading.id);
  if (reading.photoId) {
    await deletePhoto(reading.photoId);
  }
}

export async function saveAppliance(appliance: Appliance): Promise<void> {
  await putItem(STORES.appliances, appliance);
}

export async function removeAppliance(applianceId: string): Promise<void> {
  await deleteItem(STORES.appliances, applianceId);
}

export async function saveRateSchedule(schedule: RateSchedule): Promise<void> {
  await putItem(STORES.rateSchedules, schedule);
}

export function buildBackupPayload(state: HydratedState): AppBackupPayload {
  return {
    app: 'metery',
    version: 1,
    exportedAt: new Date().toISOString(),
    meters: state.meters,
    readings: state.readings,
    appliances: state.appliances,
    rateSchedules: state.rateSchedules,
  };
}

export async function importBackupPayload(payload: AppBackupPayload): Promise<HydratedState> {
  if (payload.app !== 'metery' || !Array.isArray(payload.meters) || !Array.isArray(payload.readings)) {
    throw new Error('Invalid Metery backup file.');
  }

  await Promise.all([
    clearStore(STORES.meters),
    clearStore(STORES.readings),
    clearStore(STORES.appliances),
    clearStore(STORES.rateSchedules),
  ]);

  const rateSchedules =
    Array.isArray(payload.rateSchedules) && payload.rateSchedules.length > 0
      ? payload.rateSchedules
      : cloneSchedules(DEFAULT_RATE_SCHEDULES);
  const appliances = Array.isArray(payload.appliances) ? payload.appliances : [];

  for (const m of payload.meters) await putItem(STORES.meters, m);
  for (const r of payload.readings) await putItem(STORES.readings, r);
  for (const a of appliances) await putItem(STORES.appliances, a);
  for (const rs of rateSchedules) await putItem(STORES.rateSchedules, rs);
  await putItem(STORES.meta, true, 'initialized');

  return { meters: payload.meters, readings: payload.readings, appliances, rateSchedules };
}
