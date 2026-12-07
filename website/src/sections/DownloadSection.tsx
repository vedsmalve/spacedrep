import React, { useEffect, useState } from 'react';
import {
  AlertCircle,
  Calendar,
  CheckCircle2,
  Code2,
  Download,
  ExternalLink,
  FileArchive,
  RefreshCw,
  ShieldCheck,
  Smartphone,
} from 'lucide-react';
import { RevealOnScroll } from '../components/RevealOnScroll';

interface GitHubAsset {
  name: string;
  browser_download_url: string;
  size: number;
}

interface GitHubRelease {
  tag_name: string;
  name?: string;
  published_at?: string;
  body?: string;
  draft?: boolean;
  prerelease?: boolean;
  html_url?: string;
  assets?: GitHubAsset[];
}

type ReleaseFetchState =
  | { status: 'loading' }
  | {
      status: 'ready';
      version: string;
      publishedDate: string;
      apkSizeLabel: string;
      downloadUrl: string;
      releaseNotes: string;
      releasePageUrl: string;
    }
  | { status: 'not-published' }
  | { status: 'missing-asset'; version: string; releasePageUrl: string }
  | { status: 'error'; message: string };

const GITHUB_API_LATEST = 'https://api.github.com/repos/vedsmalve/spacedrep/releases/latest';
const GITHUB_REPO_URL = 'https://github.com/vedsmalve/spacedrep';
const GITHUB_RELEASES_URL = 'https://github.com/vedsmalve/spacedrep/releases';
const CANONICAL_APK_NAME = 'SpacedRep-universal.apk';

function formatBytes(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return 'Unknown size';
  const mb = bytes / (1024 * 1024);
  return `${mb.toFixed(1)} MB`;
}

function formatDate(iso?: string): string {
  if (!iso) return 'Date unavailable';
  const parsed = new Date(iso);
  if (Number.isNaN(parsed.getTime())) return 'Date unavailable';
  return parsed.toLocaleDateString('en-US', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  });
}

const INSTALL_STEPS = [
  {
    step: '1',
    title: 'Download from the official source',
    description:
      'Tap "Download SpacedRep for Android" above to download SpacedRep-universal.apk directly from official GitHub Releases.',
  },
  {
    step: '2',
    title: 'Open the downloaded APK',
    description:
      'Tap the download notification or open SpacedRep-universal.apk from your browser downloads or Android Files app.',
  },
  {
    step: '3',
    title: 'Authorize your browser/installer source',
    description:
      'Android requires per-app permission for installations outside an app store. If prompted, allow installation only for that browser or file manager.',
  },
  {
    step: '4',
    title: 'Review the system prompt & install',
    description:
      'Confirm the Android package installer prompt, tap Install, and open SpacedRep. Future updates can be checked right inside Settings.',
  },
];

export const DownloadSection: React.FC = () => {
  const [state, setState] = useState<ReleaseFetchState>({ status: 'loading' });

  const fetchLatestRelease = async () => {
    setState({ status: 'loading' });
    try {
      const res = await fetch(GITHUB_API_LATEST, {
        headers: { Accept: 'application/vnd.github+json' },
      });

      if (res.status === 404) {
        setState({ status: 'not-published' });
        return;
      }

      if (!res.ok) {
        setState({
          status: 'error',
          message: `GitHub Releases API returned HTTP ${res.status}. You can check releases directly on GitHub.`,
        });
        return;
      }

      const data = (await res.json()) as GitHubRelease;
      if (!data || typeof data.tag_name !== 'string' || data.draft || data.prerelease) {
        setState({ status: 'not-published' });
        return;
      }

      const apkAsset = data.assets?.find((a) => a.name === CANONICAL_APK_NAME);
      const releasePageUrl = data.html_url || GITHUB_RELEASES_URL;

      if (!apkAsset || !apkAsset.browser_download_url) {
        setState({
          status: 'missing-asset',
          version: data.tag_name,
          releasePageUrl,
        });
        return;
      }

      setState({
        status: 'ready',
        version: data.tag_name,
        publishedDate: formatDate(data.published_at),
        apkSizeLabel: formatBytes(apkAsset.size),
        downloadUrl: apkAsset.browser_download_url,
        releaseNotes: data.body?.trim() || 'Stable Android universal APK release.',
        releasePageUrl,
      });
    } catch {
      setState({
        status: 'error',
        message: 'Could not reach GitHub Releases API right now. Please view releases directly on GitHub.',
      });
    }
  };

  useEffect(() => {
    void fetchLatestRelease();
  }, []);

  return (
    <section
      id="download"
      className="scroll-mt-16 border-b border-slate-200/80 bg-white py-20 sm:py-24 dark:border-slate-800/80 dark:bg-[#0B0F1A]"
    >
      <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        <RevealOnScroll>
          <div className="mx-auto max-w-3xl text-center">
            <span className="inline-flex items-center gap-2 rounded-full border border-indigo-200 bg-indigo-50 px-3.5 py-1 text-xs font-semibold uppercase tracking-wider text-indigo-700 dark:border-indigo-500/30 dark:bg-indigo-500/15 dark:text-sky-300">
              <Smartphone className="h-3.5 w-3.5" aria-hidden="true" />
              Direct Android Distribution
            </span>

            <h2 className="mt-4 text-3xl font-extrabold tracking-tight text-slate-900 sm:text-4xl dark:text-white">
              SpacedRep — Learn smarter, remember longer.
            </h2>

            <p className="mt-3 text-base leading-relaxed text-slate-600 sm:text-lg dark:text-slate-300">
              Download SpacedRep for free. Build better learning habits with spaced repetition — distributed directly via
              official signed GitHub Releases with built-in update verification.
            </p>
          </div>
        </RevealOnScroll>

        <RevealOnScroll delayMs={80}>
          <div className="mt-12 grid gap-8 lg:grid-cols-12">
            {/* Release Card */}
            <div className="rounded-[2rem] border border-slate-200 bg-slate-50/90 p-7 shadow-sm lg:col-span-7 dark:border-slate-800 dark:bg-slate-900/60">
              {state.status === 'loading' && (
                <div className="flex min-h-56 flex-col items-center justify-center gap-3 text-center">
                  <RefreshCw className="h-6 w-6 animate-spin text-indigo-600 dark:text-sky-400" aria-hidden="true" />
                  <p className="text-sm font-medium text-slate-600 dark:text-slate-300">
                    Fetching latest stable release from GitHub...
                  </p>
                </div>
              )}

              {state.status === 'ready' && (
                <div>
                  <div className="flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-500/10 px-3 py-1 text-xs font-bold text-emerald-700 dark:text-emerald-300">
                        <CheckCircle2 className="h-3.5 w-3.5" aria-hidden="true" />
                        Latest Stable Release
                      </span>
                      <h3 className="mt-2 text-2xl font-extrabold text-slate-900 dark:text-white">
                        SpacedRep {state.version}
                      </h3>
                    </div>

                    <a
                      href={state.downloadUrl}
                      className="inline-flex min-h-12 items-center gap-2.5 rounded-2xl bg-indigo-600 px-6 py-3 text-sm font-bold text-white shadow-md shadow-indigo-600/20 transition-all hover:bg-indigo-700 dark:bg-indigo-500 dark:hover:bg-indigo-400"
                    >
                      <Download className="h-4 w-4" aria-hidden="true" />
                      Download SpacedRep for Android
                    </a>
                  </div>

                  <dl className="mt-6 grid grid-cols-2 gap-4 rounded-2xl border border-slate-200 bg-white p-4 sm:grid-cols-3 dark:border-slate-800 dark:bg-slate-950/60">
                    <div>
                      <dt className="flex items-center gap-1.5 text-xs font-medium text-slate-500 dark:text-slate-400">
                        <Calendar className="h-3.5 w-3.5" aria-hidden="true" />
                        Release Date
                      </dt>
                      <dd className="mt-1 text-sm font-bold text-slate-900 dark:text-white">{state.publishedDate}</dd>
                    </div>
                    <div>
                      <dt className="flex items-center gap-1.5 text-xs font-medium text-slate-500 dark:text-slate-400">
                        <FileArchive className="h-3.5 w-3.5" aria-hidden="true" />
                        Universal APK
                      </dt>
                      <dd className="mt-1 text-sm font-bold text-slate-900 dark:text-white">{state.apkSizeLabel}</dd>
                    </div>
                    <div className="col-span-2 sm:col-span-1">
                      <dt className="flex items-center gap-1.5 text-xs font-medium text-slate-500 dark:text-slate-400">
                        <Smartphone className="h-3.5 w-3.5" aria-hidden="true" />
                        Compatibility
                      </dt>
                      <dd className="mt-1 text-sm font-bold text-slate-900 dark:text-white">Android 8.0+ (API 26)</dd>
                    </div>
                  </dl>

                  <div className="mt-6">
                    <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
                      Release Notes
                    </h4>
                    <pre className="mt-2 max-h-40 overflow-y-auto whitespace-pre-wrap rounded-2xl border border-slate-200 bg-white p-4 font-sans text-sm leading-relaxed text-slate-700 dark:border-slate-800 dark:bg-slate-950/60 dark:text-slate-300">
                      {state.releaseNotes}
                    </pre>
                  </div>
                </div>
              )}

              {(state.status === 'not-published' || state.status === 'missing-asset' || state.status === 'error') && (
                <div className="flex flex-col justify-between gap-5">
                  <div className="flex items-start gap-3">
                    <AlertCircle className="mt-0.5 h-5 w-5 shrink-0 text-amber-500" aria-hidden="true" />
                    <div>
                      <h3 className="text-lg font-bold text-slate-900 dark:text-white">
                        {state.status === 'not-published'
                          ? 'First public release is being prepared'
                          : state.status === 'missing-asset'
                            ? `Release ${state.version} APK asset not attached yet`
                            : 'Unable to load release metadata'}
                      </h3>
                      <p className="mt-1 text-sm leading-relaxed text-slate-600 dark:text-slate-300">
                        {state.status === 'not-published'
                          ? 'No signed public GitHub Release has been published yet. Once the first signed universal APK is published, the direct download button will appear here automatically.'
                          : state.status === 'missing-asset'
                            ? `Release ${state.version} was found on GitHub, but ${CANONICAL_APK_NAME} is not attached yet.`
                            : state.message}
                      </p>
                    </div>
                  </div>

                  <div className="flex flex-wrap gap-3">
                    <a
                      href={state.status === 'missing-asset' ? state.releasePageUrl : GITHUB_RELEASES_URL}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex min-h-11 items-center gap-2 rounded-xl bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-indigo-700 dark:bg-indigo-500 dark:hover:bg-indigo-400"
                    >
                      View GitHub Releases
                      <ExternalLink className="h-4 w-4" aria-hidden="true" />
                    </a>
                    <button
                      type="button"
                      onClick={() => void fetchLatestRelease()}
                      className="inline-flex min-h-11 items-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 transition-colors hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200 dark:hover:bg-slate-700"
                    >
                      <RefreshCw className="h-4 w-4" aria-hidden="true" />
                      Retry
                    </button>
                  </div>
                </div>
              )}

              <div className="mt-6 flex flex-wrap items-center gap-4 border-t border-slate-200 pt-5 text-sm dark:border-slate-800">
                <a
                  href={GITHUB_REPO_URL}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex items-center gap-1.5 font-semibold text-indigo-600 hover:underline dark:text-sky-400"
                >
                  <Code2 className="h-4 w-4" aria-hidden="true" />
                  GitHub Source Code
                </a>
                <a
                  href={GITHUB_RELEASES_URL}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex items-center gap-1.5 font-semibold text-slate-600 hover:underline dark:text-slate-300"
                >
                  <ExternalLink className="h-4 w-4" aria-hidden="true" />
                  View All Releases
                </a>
              </div>
            </div>

            {/* Installation Guide */}
            <div className="rounded-[2rem] border border-slate-200 bg-slate-50/90 p-7 shadow-sm lg:col-span-5 dark:border-slate-800 dark:bg-slate-900/60">
              <h3 className="text-lg font-bold text-slate-900 dark:text-white">Android Installation Guide</h3>
              <p className="mt-1 text-xs leading-relaxed text-slate-500 dark:text-slate-400">
                Direct APK installs require standard Android user confirmation.
              </p>

              <ol className="mt-5 space-y-4">
                {INSTALL_STEPS.map((item) => (
                  <li key={item.step} className="flex gap-3">
                    <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-indigo-600 text-xs font-bold text-white dark:bg-indigo-500">
                      {item.step}
                    </span>
                    <div>
                      <p className="text-sm font-bold text-slate-900 dark:text-white">{item.title}</p>
                      <p className="mt-0.5 text-xs leading-relaxed text-slate-600 dark:text-slate-400">
                        {item.description}
                      </p>
                    </div>
                  </li>
                ))}
              </ol>

              <div className="mt-6 rounded-2xl border border-emerald-500/25 bg-emerald-500/10 p-4">
                <div className="flex items-start gap-2.5">
                  <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600 dark:text-emerald-400" aria-hidden="true" />
                  <p className="text-xs leading-relaxed text-slate-700 dark:text-slate-200">
                    <strong>Safety reminder:</strong> Only download SpacedRep APKs from{' '}
                    <span className="font-semibold">spacedrep.pages.dev</span> or official{' '}
                    <span className="font-semibold">github.com/vedsmalve/spacedrep/releases</span>. Never disable
                    device-wide security protections.
                  </p>
                </div>
              </div>
            </div>
          </div>
        </RevealOnScroll>
      </div>
    </section>
  );
};
