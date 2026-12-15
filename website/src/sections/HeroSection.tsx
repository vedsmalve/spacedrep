import React from 'react';
import { ArrowDown, Download, Layers, ShieldCheck, Smartphone } from 'lucide-react';
import { DeviceFrame } from '../components/DeviceFrame';
import { SpacedRepLogoMark } from '../assets/SpacedRepLogo';

interface HeroSectionProps {
  onScrollToSection: (sectionId: string) => void;
}

export const HeroSection: React.FC<HeroSectionProps> = ({ onScrollToSection }) => {
  return (
    <section
      id="top"
      className="hero-backdrop-grid relative overflow-hidden border-b border-slate-200/80 dark:border-slate-800/80"
    >
      <div className="mx-auto max-w-7xl px-4 pb-16 pt-12 sm:px-6 sm:pb-24 sm:pt-16 lg:px-8 lg:pb-28 lg:pt-20">
        <div className="grid items-center gap-12 lg:grid-cols-12 lg:gap-10">
          {/* Copy Column */}
          <div className="lg:col-span-7">
            <div className="inline-flex items-center gap-2 rounded-full border border-indigo-200 bg-white/80 px-3.5 py-1.5 text-xs font-semibold text-indigo-700 shadow-xs backdrop-blur-xs dark:border-indigo-500/30 dark:bg-slate-900/80 dark:text-sky-300">
              <SpacedRepLogoMark size={18} />
              <span>SpacedRep v1.2 &middot; FSRS-6 &middot; 32 Languages &middot; 100% Free</span>
            </div>

            <h1 className="mt-6 text-4xl font-extrabold tracking-tight text-slate-900 sm:text-5xl lg:text-6xl lg:leading-[1.08] dark:text-white">
              Remember more.{' '}
              <span className="bg-gradient-to-r from-indigo-600 to-sky-500 bg-clip-text text-transparent dark:from-indigo-400 dark:to-sky-400">
                Revise smarter.
              </span>{' '}
              Learn for life.
            </h1>

            <p className="mt-6 max-w-2xl text-base leading-relaxed text-slate-600 sm:text-lg dark:text-slate-300">
              SpacedRep helps you organise what you learn, revisit it at the right time, and build lasting knowledge
              through structured revision and spaced repetition.
            </p>

            {/* Primary Actions */}
            <div className="mt-8 flex flex-wrap items-center gap-3.5">
              <button
                type="button"
                onClick={() => onScrollToSection('download')}
                className="inline-flex min-h-12 items-center gap-2 rounded-2xl bg-indigo-600 px-6 py-3 text-sm font-semibold text-white shadow-md shadow-indigo-600/20 transition-all hover:bg-indigo-700 active:scale-[0.99] dark:bg-indigo-500 dark:shadow-indigo-500/25 dark:hover:bg-indigo-400"
              >
                <Download className="h-4 w-4" aria-hidden="true" />
                Download SpacedRep for Android
              </button>

              <button
                type="button"
                onClick={() => onScrollToSection('features')}
                className="inline-flex min-h-12 items-center gap-2 rounded-2xl border border-slate-300 bg-white px-6 py-3 text-sm font-semibold text-slate-800 shadow-xs transition-colors hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100 dark:hover:bg-slate-800"
              >
                Explore Features
                <ArrowDown className="h-4 w-4" aria-hidden="true" />
              </button>
            </div>

            {/* Verified Platform Facts */}
            <dl className="mt-10 grid grid-cols-1 gap-4 border-t border-slate-200/90 pt-7 sm:grid-cols-3 dark:border-slate-800/90">
              <div className="flex items-start gap-3">
                <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-indigo-600/10 text-indigo-600 dark:bg-indigo-500/15 dark:text-indigo-400">
                  <Smartphone className="h-4 w-4" aria-hidden="true" />
                </span>
                <div>
                  <dt className="text-sm font-bold text-slate-900 dark:text-white">Native Android</dt>
                  <dd className="text-xs leading-snug text-slate-500 dark:text-slate-400">
                    Kotlin &amp; Jetpack Compose for Android 8.0–15 (API 26–35)
                  </dd>
                </div>
              </div>

              <div className="flex items-start gap-3">
                <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-sky-500/10 text-sky-600 dark:bg-sky-500/15 dark:text-sky-400">
                  <Layers className="h-4 w-4" aria-hidden="true" />
                </span>
                <div>
                  <dt className="text-sm font-bold text-slate-900 dark:text-white">FSRS-6 Engine</dt>
                  <dd className="text-xs leading-snug text-slate-500 dark:text-slate-400">
                    21-parameter stability &amp; difficulty interval calculations
                  </dd>
                </div>
              </div>

              <div className="flex items-start gap-3">
                <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-emerald-500/10 text-emerald-600 dark:bg-emerald-500/15 dark:text-emerald-400">
                  <ShieldCheck className="h-4 w-4" aria-hidden="true" />
                </span>
                <div>
                  <dt className="text-sm font-bold text-slate-900 dark:text-white">Offline &amp; Free</dt>
                  <dd className="text-xs leading-snug text-slate-500 dark:text-slate-400">
                    Local Room SQLite storage with zero ads or tracking SDKs
                  </dd>
                </div>
              </div>
            </dl>
          </div>

          {/* Genuine App Visual Column */}
          <div className="relative lg:col-span-5">
            <div
              aria-hidden="true"
              className="pointer-events-none absolute -inset-4 rounded-[3rem] bg-gradient-to-tr from-indigo-500/15 via-sky-500/10 to-violet-500/15 blur-2xl"
            />
            <div className="relative">
              <DeviceFrame
                src="/images/screenshots/home-portrait.webp"
                alt="Actual screenshot of SpacedRep on an Android device showing Today's Study Load, Start Review Session CTA, 7-Day Scheduled Workload strip, overdue review item, Projects Overview, and bottom navigation"
                formFactor="phone"
                eager
                caption="Actual SpacedRep Android capture (OnePlus Nord CE)"
              />
            </div>
          </div>
        </div>
      </div>
    </section>
  );
};
