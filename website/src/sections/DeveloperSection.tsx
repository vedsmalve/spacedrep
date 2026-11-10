import React from 'react';
import { Mail, Sparkles } from 'lucide-react';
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
            <div className="flex flex-col items-start justify-between gap-6 sm:flex-row sm:items-center">
              <div className="flex items-start gap-4">
                <SpacedRepLogoMark size={52} className="shrink-0 shadow-md" />
                <div>
                  <span className="inline-flex items-center gap-1.5 text-xs font-bold uppercase tracking-widest text-indigo-600 dark:text-sky-400">
                    <Sparkles className="h-3.5 w-3.5" aria-hidden="true" />
                    About the Creator
                  </span>
                  <h2 className="mt-1 text-2xl font-extrabold text-slate-900 dark:text-white">
                    Developed by Ved
                  </h2>
                  <p className="mt-1.5 text-sm font-medium text-slate-600 dark:text-slate-300">
                    Made with Love in India
                  </p>
                  <p className="mt-0.5 text-sm text-slate-500 dark:text-slate-400">
                    Dedicated to all lifelong learners.
                  </p>
                </div>
              </div>

              <a
                href="mailto:vedsmalve@yahoo.com"
                className="inline-flex min-h-12 items-center gap-2 rounded-2xl border border-indigo-200 bg-white px-5 py-3 text-sm font-semibold text-indigo-700 shadow-xs transition-colors hover:bg-indigo-50 dark:border-indigo-500/35 dark:bg-slate-900 dark:text-sky-300 dark:hover:bg-slate-800"
              >
                <Mail className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>vedsmalve@yahoo.com</span>
              </a>
            </div>
          </div>
        </RevealOnScroll>
      </div>
    </section>
  );
};
