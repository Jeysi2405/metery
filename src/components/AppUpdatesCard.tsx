import { useState } from 'react';
import {
  AlertCircle,
  CheckCircle2,
  Download,
  ExternalLink,
  RefreshCw,
  Smartphone,
  Globe,
} from 'lucide-react';
import {
  GITHUB_ACTIONS_URL,
  GITHUB_RELEASES_URL,
  checkForAppUpdate,
  formatBytes,
  getAppVersion,
  getLastCheckTimestamp,
  isAndroidNative,
  setLastCheckTimestamp,
  type UpdateCheckResult,
} from '../lib/updater.ts';

function formatLastChecked(iso: string | null): string {
  if (!iso) return 'Never checked';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return 'Never checked';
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
  const [checking, setChecking] = useState(false);
  const [result, setResult] = useState<UpdateCheckResult | null>(null);
  const [lastChecked, setLastChecked] = useState<string | null>(() => getLastCheckTimestamp());

  async function handleCheck() {
    setChecking(true);
    try {
      const res = await checkForAppUpdate(version);
      setResult(res);
      const now = new Date().toISOString();
      setLastCheckTimestamp(now);
      setLastChecked(now);
    } finally {
      setChecking(false);
    }
  }

  return (
    <section className="rounded-2xl border border-zinc-800/80 bg-[#111114] p-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
        <div>
          <div className="flex items-center gap-2">
            <h3 className="text-sm font-semibold text-zinc-100">App Updates</h3>
            <span className="inline-flex items-center gap-1 rounded-md border border-zinc-800 bg-zinc-950 px-1.5 py-0.5 font-mono text-[10px] font-medium text-zinc-300 tabular-nums">
              {isAndroid ? (
                <Smartphone className="h-2.5 w-2.5 text-emerald-400" />
              ) : (
                <Globe className="h-2.5 w-2.5 text-zinc-400" />
              )}
              v{version}
            </span>
          </div>
          <p className="mt-1 text-xs text-zinc-500">
            Checks GitHub Releases for newer {isAndroid ? 'Android APK builds' : 'Metery versions'}.
            {' · '}
            Last checked: <span className="text-zinc-400">{formatLastChecked(lastChecked)}</span>
          </p>
        </div>

        <button
          type="button"
          onClick={handleCheck}
          disabled={checking}
          className="inline-flex shrink-0 items-center justify-center gap-1.5 rounded-lg border border-zinc-700 bg-zinc-900 px-3.5 py-2 text-xs font-medium text-zinc-200 transition hover:border-zinc-500 hover:bg-zinc-800 hover:text-white disabled:opacity-50"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${checking ? 'animate-spin' : ''}`} />
          {checking ? 'Checking…' : 'Check for updates'}
        </button>
      </div>

      {/* Status Feedback */}
      {result && result.status === 'up_to_date' && (
        <div className="mt-4 flex items-center gap-2.5 rounded-xl border border-emerald-500/20 bg-emerald-500/10 px-3.5 py-2.5 text-xs text-emerald-200">
          <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-400" />
          <span>
            You&apos;re on the latest version (<span className="font-mono font-medium">v{result.currentVersion}</span>).
          </span>
        </div>
      )}

      {result && result.status === 'update_available' && (
        <div className="mt-4 space-y-3 rounded-xl border border-amber-500/25 bg-amber-500/10 p-4 text-xs">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <p className="font-semibold text-amber-100">
                Update available: <span className="font-mono">v{result.latestVersion}</span>
              </p>
              <p className="mt-0.5 text-[11px] text-amber-200/75">
                Current: v{result.currentVersion}
                {result.publishedAt
                  ? ` · Released ${new Date(result.publishedAt).toLocaleDateString('en-PH', {
                      month: 'short',
                      day: 'numeric',
                      year: 'numeric',
                    })}`
                  : ''}
              </p>
            </div>
            <div className="flex flex-wrap gap-2">
              {result.apkUrl ? (
                <a
                  href={result.apkUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex items-center gap-1.5 rounded-lg bg-zinc-100 px-3 py-1.5 text-xs font-semibold text-zinc-950 transition hover:bg-white"
                >
                  <Download className="h-3.5 w-3.5" />
                  Download APK{result.apkSizeBytes ? ` (${formatBytes(result.apkSizeBytes)})` : ''}
                </a>
              ) : (
                <a
                  href={result.releaseUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex items-center gap-1.5 rounded-lg bg-zinc-100 px-3 py-1.5 text-xs font-semibold text-zinc-950 transition hover:bg-white"
                >
                  <ExternalLink className="h-3.5 w-3.5" />
                  Open release
                </a>
              )}
            </div>
          </div>

          {result.notes && (
            <pre className="max-h-32 overflow-y-auto whitespace-pre-wrap rounded-lg border border-amber-500/15 bg-zinc-950/60 p-2.5 font-sans text-[11px] leading-relaxed text-zinc-300">
              {result.notes}
            </pre>
          )}

          {isAndroid && (
            <p className="text-[11px] text-amber-200/80">
              After downloading, open the APK notification to install over your current version. Your local data stays intact.
            </p>
          )}
        </div>
      )}

      {result && result.status === 'no_releases' && (
        <div className="mt-4 flex flex-col gap-2 rounded-xl border border-zinc-800 bg-zinc-950/60 px-3.5 py-3 text-xs text-zinc-400 sm:flex-row sm:items-center sm:justify-between">
          <span>No tagged GitHub Release published yet. You&apos;re running v{result.currentVersion}.</span>
          <div className="flex gap-3">
            <a
              href={GITHUB_RELEASES_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1 text-zinc-300 underline-offset-2 hover:text-white hover:underline"
            >
              Releases
              <ExternalLink className="h-3 w-3" />
            </a>
            <a
              href={GITHUB_ACTIONS_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1 text-zinc-300 underline-offset-2 hover:text-white hover:underline"
            >
              Actions APKs
              <ExternalLink className="h-3 w-3" />
            </a>
          </div>
        </div>
      )}

      {result && result.status === 'error' && (
        <div className="mt-4 flex items-center gap-2.5 rounded-xl border border-rose-500/25 bg-rose-500/10 px-3.5 py-2.5 text-xs text-rose-200">
          <AlertCircle className="h-4 w-4 shrink-0 text-rose-400" />
          <span>{result.message}</span>
        </div>
      )}
    </section>
  );
}
