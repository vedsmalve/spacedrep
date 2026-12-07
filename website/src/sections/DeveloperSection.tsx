import React from 'react';
import { Coffee, Github, Globe, Heart, Mail, Sparkles } from 'lucide-react';
import { SpacedRepLogoMark } from '../assets/SpacedRepLogo';
import { RevealOnScroll } from '../components/RevealOnScroll';

export const DeveloperSection: React.FC = () => {
  return (
    <section
      id="developer"
      className="scroll-mt-16 border-b border-slate-200/80 bg-white py-20 sm:py-24 dark:border-slate-800/80 dark:bg-[#0B101B]"
    >
      <div className="mx-auto max-w-4xl px-4 sm:px-6 lg:px-8">
        <RevealOnScroll>
          <div className="rounded-3xl border border-slate-200 bg-slate-50/80 p-8 shadow-xs sm:p-10 dark:border-slate-800 dark:bg-[#111827]">
            {/* Creator Attribution */}
            <div className="flex flex-col items-start justify-between gap-6 sm:flex-row sm:items-center">
              <div className="flex items-start gap-4">
                <SpacedRepLogoMark size={56} className="shrink-0 shadow-md" />
                <div>
                  <span className="inline-flex items-center gap-1.5 text-xs font-bold uppercase tracking-widest text-indigo-600 dark:text-sky-400">
                    <Sparkles className="h-3.5 w-3.5" aria-hidden="true" />
                    About the Creator
                  </span>
                  <h2 className="mt-1 text-2xl font-extrabold text-slate-900 dark:text-white">
                    Developed by Ved
                  </h2>
                  <p className="mt-1.5 inline-flex items-center gap-1.5 text-sm font-medium text-slate-700 dark:text-slate-300">
                    <span>Made with</span>
                    <Heart className="h-4 w-4 fill-pink-500 text-pink-500" aria-hidden="true" />
                    <span>in India</span>
                  </p>
                  <p className="mt-0.5 text-sm font-medium text-slate-500 dark:text-slate-400">
                    Dedicated to all lifelong learners.
                  </p>
                </div>
              </div>

              {/* Developer Links */}
              <div className="flex flex-wrap gap-2.5">
                <a
                  href="mailto:vedsmalve@yahoo.com"
                  className="inline-flex min-h-11 items-center gap-2 rounded-2xl border border-indigo-200 bg-white px-4 py-2.5 text-xs font-semibold text-indigo-700 shadow-xs transition-colors hover:bg-indigo-50 dark:border-indigo-500/35 dark:bg-slate-900 dark:text-sky-300 dark:hover:bg-slate-800"
                >
                  <Mail className="h-4 w-4 shrink-0" aria-hidden="true" />
                  <span>vedsmalve@yahoo.com</span>
                </a>
                <a
                  href="https://github.com/vedsmalve/spacedrep"
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex min-h-11 items-center gap-2 rounded-2xl border border-slate-200 bg-white px-4 py-2.5 text-xs font-semibold text-slate-700 shadow-xs transition-colors hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200 dark:hover:bg-slate-800"
                >
                  <Github className="h-4 w-4 shrink-0" aria-hidden="true" />
                  <span>GitHub</span>
                </a>
                <a
                  href="https://spacedrep.pages.dev/"
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex min-h-11 items-center gap-2 rounded-2xl border border-slate-200 bg-white px-4 py-2.5 text-xs font-semibold text-slate-700 shadow-xs transition-colors hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200 dark:hover:bg-slate-800"
                >
                  <Globe className="h-4 w-4 shrink-0" aria-hidden="true" />
                  <span>Website</span>
                </a>
              </div>
            </div>

            {/* Voluntary Creator Support Block */}
            <div className="mt-8 rounded-2xl border border-amber-300/60 bg-amber-50/70 p-6 dark:border-amber-500/30 dark:bg-amber-950/20">
              <div className="flex flex-col items-start justify-between gap-5 sm:flex-row sm:items-center">
                <div>
                  <h3 className="text-base font-bold text-amber-950 dark:text-amber-200">
                    Support SpacedRep Development
                  </h3>
                  <p className="mt-1 text-xs leading-relaxed text-amber-900/80 dark:text-amber-300/80">
                    SpacedRep is completely free for everyone. Voluntary creator contributions help support ongoing
                    maintenance and improvements. Contributions are 100% optional and do not unlock any premium features
                    or content—all features remain open to every learner.
                  </p>
                </div>

                <a
                  href="https://buymeacoffee.com/85g9ud6uzm"
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex min-h-12 shrink-0 items-center gap-2.5 rounded-2xl bg-[#FFDD00] px-5 py-3 text-sm font-bold text-slate-950 shadow-sm transition-all hover:bg-[#FFE433] hover:shadow-md focus:outline-hidden focus:ring-2 focus:ring-amber-400"
                >
                  <Coffee className="h-5 w-5 shrink-0" aria-hidden="true" />
                  <span>Buy Me a Coffee</span>
                </a>
              </div>
            </div>
          </div>
        </RevealOnScroll>
      </div>
    </section>
  );
};
