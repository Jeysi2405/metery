import { Capacitor, registerPlugin, type PluginListenerHandle } from '@capacitor/core';

export const GITHUB_REPO = 'Jeysi2405/metery';
export const GITHUB_RELEASES_API = `https://api.github.com/repos/${GITHUB_REPO}/releases/latest`;
export const GITHUB_RELEASES_URL = `https://github.com/${GITHUB_REPO}/releases`;
export const GITHUB_ACTIONS_URL = `https://github.com/${GITHUB_REPO}/actions`;

export interface DownloadProgressEvent {
  progress: number;
  downloadedBytes: number;
  totalBytes: number;
}

interface AppUpdaterNative {
  getOtaVersion(): Promise<{ version: string | null; path: string | null }>;
  resetOta(): Promise<void>;
  canInstallPackages(): Promise<{ allowed: boolean }>;
  openInstallPermissionSettings(): Promise<void>;
  cancelDownload(): Promise<void>;
  downloadAndApplyOta(options: {
    url: string;
    version: string;
  }): Promise<{ applied: boolean; version: string }>;
  downloadAndInstall(options: {
    url: string;
    fileName?: string;
  }): Promise<{ started?: boolean; needsPermission?: boolean; filePath?: string }>;
  addListener(
    eventName: 'downloadProgress',
    listenerFunc: (event: DownloadProgressEvent) => void,
  ): Promise<PluginListenerHandle>;
}

export const AppUpdater = registerPlugin<AppUpdaterNative>('AppUpdater');

export interface ReleaseAsset {
  name: string;
  size: number;
  browser_download_url: string;
}

export interface GitHubRelease {
  tag_name: string;
  name: string;
  body: string;
  html_url: string;
  published_at: string;
  assets: ReleaseAsset[];
}

export type UpdateCheckResult =
  | {
      status: 'update_available';
      currentVersion: string;
      latestVersion: string;
      releaseName: string;
      notes: string;
      publishedAt: string;
      releaseUrl: string;
      apkUrl: string | null;
      apkName: string | null;
      apkSizeBytes: number | null;
      otaUrl: string | null;
      otaSizeBytes: number | null;
    }
  | {
      status: 'up_to_date';
      currentVersion: string;
      latestVersion: string;
      releaseUrl: string;
    }
  | {
      status: 'no_releases';
      currentVersion: string;
    }
  | {
      status: 'error';
      currentVersion: string;
      message: string;
    };

export function getAppVersion(): string {
  return typeof __APP_VERSION__ !== 'undefined' ? __APP_VERSION__ : '0.1.0';
}

export function isAndroidNative(): boolean {
  try {
    return Capacitor.isNativePlatform() && Capacitor.getPlatform() === 'android';
  } catch {
    return false;
  }
}

export function normalizeVersion(raw: string): string {
  return raw.trim().replace(/^(ota-)?v/i, '');
}

/**
 * Returns positive if `a > b`, negative if `a < b`, 0 if equal.
 */
export function compareVersions(a: string, b: string): number {
  const pa = normalizeVersion(a).split('-')[0].split('.').map((n) => Number.parseInt(n, 10) || 0);
  const pb = normalizeVersion(b).split('-')[0].split('.').map((n) => Number.parseInt(n, 10) || 0);
  const len = Math.max(pa.length, pb.length, 3);
  for (let i = 0; i < len; i++) {
    const va = pa[i] ?? 0;
    const vb = pb[i] ?? 0;
    if (va !== vb) return va - vb;
  }
  return 0;
}

export function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export async function checkForAppUpdate(
  currentVersion = getAppVersion(),
): Promise<UpdateCheckResult> {
  try {
    const res = await fetch(GITHUB_RELEASES_API, {
      headers: {
        Accept: 'application/vnd.github+json',
      },
      cache: 'no-store',
    });

    if (res.status === 404) {
      return { status: 'no_releases', currentVersion: normalizeVersion(currentVersion) };
    }

    if (!res.ok) {
      return {
        status: 'error',
        currentVersion: normalizeVersion(currentVersion),
        message:
          res.status === 403
            ? 'GitHub rate limit reached. Try again in a few minutes.'
            : `Update check failed (HTTP ${res.status}).`,
      };
    }

    const release = (await res.json()) as GitHubRelease;
    const latestVersion = normalizeVersion(release.tag_name || '');
    const currentNorm = normalizeVersion(currentVersion);

    if (compareVersions(latestVersion, currentNorm) > 0) {
      const apkAsset =
        release.assets?.find((a) => a.name.toLowerCase().endsWith('.apk')) ?? null;
      const otaAsset =
        release.assets?.find((a) => a.name.toLowerCase().endsWith('.zip') && a.name.toLowerCase().includes('web')) ??
        null;
      return {
        status: 'update_available',
        currentVersion: currentNorm,
        latestVersion,
        releaseName: release.name || `v${latestVersion}`,
        notes: (release.body || '').trim(),
        publishedAt: release.published_at,
        releaseUrl: release.html_url || GITHUB_RELEASES_URL,
        apkUrl: apkAsset?.browser_download_url ?? null,
        apkName: apkAsset?.name ?? null,
        apkSizeBytes: apkAsset?.size ?? null,
        otaUrl: otaAsset?.browser_download_url ?? null,
        otaSizeBytes: otaAsset?.size ?? null,
      };
    }

    return {
      status: 'up_to_date',
      currentVersion: currentNorm,
      latestVersion: latestVersion || currentNorm,
      releaseUrl: release.html_url || GITHUB_RELEASES_URL,
    };
  } catch {
    return {
      status: 'error',
      currentVersion: normalizeVersion(currentVersion),
      message: 'Offline or unable to reach GitHub. Check your internet connection.',
    };
  }
}

const LAST_CHECK_KEY = 'metery_last_update_check';

export function getLastCheckTimestamp(): string | null {
  try {
    return localStorage.getItem(LAST_CHECK_KEY);
  } catch {
    return null;
  }
}

export function setLastCheckTimestamp(iso = new Date().toISOString()): void {
  try {
    localStorage.setItem(LAST_CHECK_KEY, iso);
  } catch {
    // ignore storage errors
  }
}
