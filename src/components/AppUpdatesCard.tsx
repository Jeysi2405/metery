import { useEffect, useRef, useState } from 'react';
import {
  AlertCircle,
  CheckCircle2,
  Download,
  ExternalLink,
  RefreshCw,
  ShieldCheck,
  Smartphone,
  Sparkles,
  X,
} from 'lucide-react';
import type { PluginListenerHandle } from '@capacitor/core';
import {
  AppUpdater,
  GITHUB_ACTIONS_URL,
  GITHUB_RELEASES_URL,
  checkForAppUpdate,
  formatBytes,
  getAppVersion,
  getLastCheckTimestamp,
  isAndroidNative,
  setLastCheckTimestamp,
  type DownloadProgressEvent,
  type UpdateCheckResult,
} from '../lib/updater.ts';

function formatLastChecked(iso: string | null): string {
  if (!iso) return 'Never';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return 'Never';
  return d.toLocaleString('en-PH', {
    month: 'short',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  });
}

export function AppUpdatesCard() {
  const version = getAppVersion();
  const isAndroid = isAndroidNative();
  const [otaVersion, setOtaVersion] = useState<string | null>(null);
  const [checking, setChecking] = useState(false);
  const [result, setResult] = useState<UpdateCheckResult | null>(null);
  const [lastChecked, setLastChecked] = useState<string | null>(() => getLastCheckTimestamp());
  const [downloading, setDownloading] = useState(false);
  const [progress, setProgress] = useState<DownloadProgressEvent | null>(null);
  const [statusLabel, setStatusLabel] = useState('Downloading…');
  const [installError, setInstallError] = useState<string | null>(null);
  const [needsPerm, setNeedsPerm] = useState(false);
  const listenerRef = useRef<PluginListenerHandle | null>(null);

  useEffect(() => {
    if (isAndroid) {
      AppUpdater.getOtaVersion()
        .then((res) => {
          if (res?.version) setOtaVersion(res.version);
        })
        .catch(() => {});
    }
    return () => {
      listenerRef.current?.remove();
    };
  }, [isAndroid]);

  const effectiveVersion = otaVersion ?? version;

  async function handleCheck() {
    setChecking(true);
    setInstallError(null);
    setNeedsPerm(false);
    try {
      const res = await checkForAppUpdate(effectiveVersion);
      setResult(res);
      const now = new Date().toISOString();
      setLastCheckTimestamp(now);
      setLastChecked(now);
    } finally {
      setChecking(false);
    }
  }

  async function handleQuickOtaUpdate() {
    if (!result || result.status !== 'update_available' || !result.otaUrl) return;
    setInstallError(null);
    setNeedsPerm(false);
    setDownloading(true);
    setStatusLabel('Applying instant update…');
    setProgress({ progress: 0, downloadedBytes: 0, totalBytes: result.otaSizeBytes ?? 0 });

    try {
      listenerRef.current?.remove();
      listenerRef.current = await AppUpdater.addListener('downloadProgress', (ev) => {
        setProgress(ev);
      });

      await AppUpdater.downloadAndApplyOta({
        url: result.otaUrl,
        version: result.latestVersion,
      });
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Quick update failed.';
      if (!msg.toLowerCase().includes('cancelled')) {
        setInstallError(msg);
      }
    } finally {
      setDownloading(false);
      listenerRef.current?.remove();
      listenerRef.current = null;
    }
  }

  async function handleApkInstall() {
    if (!result || result.status !== 'update_available' || !result.apkUrl) return;
    setInstallError(null);
    setNeedsPerm(false);

    if (!isAndroid) {
      window.open(result.apkUrl, '_blank', 'noopener,noreferrer');
      return;
    }

    setDownloading(true);
    setStatusLabel('Downloading APK…');
    setProgress({ progress: 0, downloadedBytes: 0, totalBytes: result.apkSizeBytes ?? 0 });

    try {
      listenerRef.current?.remove();
      listenerRef.current = await AppUpdater.addListener('downloadProgress', (ev) => {
        setProgress(ev);
      });

      const res = await AppUpdater.downloadAndInstall({
        url: result.apkUrl,
        fileName: result.apkName ?? `metery-v${result.latestVersion}.apk`,
      });

      if (res.needsPermission) {
        setNeedsPerm(true);
      }
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Download failed.';
      if (!msg.toLowerCase().includes('cancelled')) {
        setInstallError(msg);
      }
    } finally {
      setDownloading(false);
      listenerRef.current?.remove();
      listenerRef.current = null;
    }
  }

  async function handleCancel() {
    if (isAndroid) {
      await AppUpdater.cancelDownload();
    }
    setDownloading(false);
    setProgress(null);
  }

  async function handleOpenPermSettings() {
    await AppUpdater.openInstallPermissionSettings();
    setNeedsPerm(false);
  }

  return (
    <section className="rounded-2xl border border-zinc-800/80 bg-[#111114] p-4 sm:p-5">
      <div className="flex items-center justify-between gap-3">
        <div className="min-w-0">
          <div className="flex items-center gap-2">
            <h3 className="text-sm font-semibold text-zinc-100">App Updates</h3>
            <span className="inline-flex items-center gap-1 rounded-md border border-zinc-800 bg-zinc-950 px-1.5 py-0.5 font-mono text-[10px] font-medium text-zinc-300 tabular-nums">
              <Smartphone className="h-2.5 w-2.5 text-cyan-400" />
              v{effectiveVersion}
            </span>
          </div>
          <p className="mt-0.5 text-[11px] text-zinc-500">
            Last checked: <span className="text-zinc-400">{formatLastChecked(lastChecked)}</span>
          </p>
        </div>

        <button
          type="button"
          onClick={handleCheck}
          disabled={checking || downloading}
          className="inline-flex shrink-0 items-center gap-1.5 rounded-xl border border-zinc-700/80 bg-zinc-900 px-3 py-2 text-xs font-medium text-zinc-200 transition active:scale-[0.98] hover:border-zinc-500 hover:bg-zinc-800 disabled:opacity-50"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${checking ? 'animate-spin' : ''}`} />
          {checking ? 'Checking' : 'Check'}
        </button>
      </div>

      {/* Up to date */}
      {result && result.status === 'up_to_date' && (
        <div className="mt-3.5 flex items-center gap-2.5 rounded-xl border border-emerald-500/20 bg-emerald-500/10 px-3.5 py-2.5 text-xs text-emerald-200">
          <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-400" />
          <span>
            You&apos;re up to date (<span className="font-mono font-medium">v{result.currentVersion}</span>).
          </span>
        </div>
      )}

      {/* Update Available */}
      {result && result.status === 'update_available' && (
        <div className="mt-3.5 space-y-3 rounded-xl border border-cyan-500/25 bg-cyan-500/10 p-3.5 text-xs">
          <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <p className="font-semibold text-cyan-100">
                New version <span className="font-mono">v{result.latestVersion}</span>
              </p>
              <p className="mt-0.5 text-[11px] text-cyan-200/75">
                v{result.currentVersion} → v{result.latestVersion}
                {result.otaSizeBytes
                  ? ` · ${formatBytes(result.otaSizeBytes)} instant`
                  : result.apkSizeBytes
                    ? ` · ${formatBytes(result.apkSizeBytes)} APK`
                    : ''}
              </p>
            </div>

            {!downloading && (
              <div className="flex flex-wrap gap-2">
                {isAndroid && result.otaUrl && (
                  <button
                    type="button"
                    onClick={handleQuickOtaUpdate}
                    className="inline-flex shrink-0 items-center gap-1.5 rounded-lg bg-cyan-400 px-3 py-1.5 text-xs font-semibold text-zinc-950 transition active:scale-[0.98] hover:bg-cyan-300"
                  >
                    <Sparkles className="h-3.5 w-3.5" />
                    Instant update
                  </button>
                )}
                {result.apkUrl && (
                  <button
                    type="button"
                    onClick={handleApkInstall}
                    className={`inline-flex shrink-0 items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition active:scale-[0.98] ${
                      isAndroid && result.otaUrl
                        ? 'border border-zinc-700 bg-zinc-900 text-zinc-200 hover:bg-zinc-800'
                        : 'bg-zinc-50 text-zinc-950 hover:bg-white'
                    }`}
                  >
                    <Download className="h-3.5 w-3.5" />
                    {isAndroid && result.otaUrl ? 'Full APK' : isAndroid ? 'Update now' : 'Download APK'}
                  </button>
                )}
              </div>
            )}
          </div>

          {downloading && (
            <div className="space-y-2 rounded-lg border border-cyan-500/20 bg-zinc-950/60 p-3">
              <div className="flex items-center justify-between text-[11px]">
                <span className="text-zinc-300">
                  {statusLabel}{' '}
                  <strong className="font-mono text-cyan-300 tabular-nums">
                    {progress?.progress ?? 0}%
                  </strong>
                </span>
                <button
                  type="button"
                  onClick={handleCancel}
                  className="inline-flex items-center gap-1 text-zinc-500 hover:text-zinc-200"
                >
                  <X className="h-3 w-3" />
                  Cancel
                </button>
              </div>
              <div className="h-1.5 overflow-hidden rounded-full bg-zinc-800">
                <div
                  className="h-full rounded-full bg-cyan-400 transition-all duration-150"
                  style={{ width: `${progress?.progress ?? 0}%` }}
                />
              </div>
              {progress && progress.totalBytes > 0 && (
                <p className="font-mono text-[10px] text-zinc-500 tabular-nums">
                  {formatBytes(progress.downloadedBytes)} / {formatBytes(progress.totalBytes)}
                </p>
              )}
            </div>
          )}

          {needsPerm && (
            <div className="flex flex-col gap-2 rounded-lg border border-amber-500/30 bg-amber-500/10 p-3 text-[11px] text-amber-200 sm:flex-row sm:items-center sm:justify-between">
              <span className="flex items-center gap-2">
                <ShieldCheck className="h-4 w-4 shrink-0 text-amber-400" />
                Allow &ldquo;Install unknown apps&rdquo; once for Metery to install full APKs.
              </span>
              <button
                type="button"
                onClick={handleOpenPermSettings}
                className="shrink-0 rounded-lg bg-amber-400 px-2.5 py-1.5 font-semibold text-zinc-950"
              >
                Open setting
              </button>
            </div>
          )}

          {installError && (
            <p className="flex items-center gap-1.5 text-[11px] text-rose-300">
              <AlertCircle className="h-3.5 w-3.5 shrink-0" />
              {installError}
            </p>
          )}

          {result.notes && !downloading && (
            <pre className="max-h-24 overflow-y-auto whitespace-pre-wrap rounded-lg border border-zinc-800/80 bg-zinc-950/60 p-2.5 font-sans text-[11px] leading-relaxed text-zinc-400">
              {result.notes}
            </pre>
          )}
        </div>
      )}

      {result && result.status === 'no_releases' && (
        <div className="mt-3.5 flex items-center justify-between gap-2 rounded-xl border border-zinc-800 bg-zinc-950/60 px-3.5 py-2.5 text-xs text-zinc-400">
          <span>No releases published yet.</span>
          <div className="flex gap-3">
            <a
              href={GITHUB_RELEASES_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1 text-zinc-300 hover:text-white"
            >
              Releases <ExternalLink className="h-3 w-3" />
            </a>
            <a
              href={GITHUB_ACTIONS_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1 text-zinc-300 hover:text-white"
            >
              Actions <ExternalLink className="h-3 w-3" />
            </a>
          </div>
        </div>
      )}

      {result && result.status === 'error' && (
        <div className="mt-3.5 flex items-center gap-2 rounded-xl border border-rose-500/25 bg-rose-500/10 px-3.5 py-2.5 text-xs text-rose-200">
          <AlertCircle className="h-4 w-4 shrink-0 text-rose-400" />
          <span>{result.message}</span>
        </div>
      )}
    </section>
  );
}
