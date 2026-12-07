import React from 'react';
import { Ban, CheckCircle2, HeartHandshake } from 'lucide-react';
import { RevealOnScroll } from '../components/RevealOnScroll';

const COMMITMENTS = [
  'No advertisements.',
  'No paid subscriptions.',
  'No premium feature restrictions.',
  'No paywalls or compulsory fees.',
  'No feature lockouts.',
];

export const PhilosophySection: React.FC = () => {
  return (
    <section
      id="philosophy"
      className="scroll-mt-16 border-b border-slate-200/80 bg-slate-50 py-20 sm:py-24 dark:border-slate-800/80 dark:bg-[#090D16]"
    >
      <div className="mx-auto max-w-5xl px-4 sm:px-6 lg:px-8">
        <RevealOnScroll>
          <div className="relative overflow-hidden rounded-[2rem] border border-indigo-200/80 bg-gradient-to-br from-indigo-600 via-indigo-700 to-slate-900 p-8 text-white shadow-xl sm:p-12 dark:border-indigo-500/30">
            <div
              aria-hidden="true"
              className="pointer-events-none absolute -right-24 -top-24 h-72 w-72 rounded-full bg-sky-400/20 blur-3xl"
            />
            <div className="relative">
              <span className="inline-flex items-center gap-2 rounded-full border border-white/20 bg-white/10 px-3.5 py-1 text-xs font-semibold uppercase tracking-wider text-sky-200">
                <HeartHandshake className="h-3.5 w-3.5" aria-hidden="true" />
                Product Philosophy
              </span>

              <h2 className="mt-5 text-3xl font-extrabold tracking-tight sm:text-4xl">
                A better way to learn should be accessible to everyone.
              </h2>

              <p className="mt-4 max-w-2xl text-base leading-relaxed text-indigo-100 sm:text-lg">
                SpacedRep is built and intended to remain completely free for every student, exam candidate, and
                curious learner—with every theme, analytics chart, FSRS parameter, and backup tool unlocked from day
                one.
              </p>

              <div className="mt-8 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
                {COMMITMENTS.map((line) => (
                  <div
                    key={line}
                    className="flex items-center gap-2.5 rounded-2xl border border-white/15 bg-white/10 px-4 py-3 text-sm font-semibold backdrop-blur-xs"
                  >
                    <Ban className="h-4 w-4 shrink-0 text-sky-300" aria-hidden="true" />
                    <span>{line}</span>
                  </div>
                ))}
                <div className="flex items-center gap-2.5 rounded-2xl border border-emerald-300/30 bg-emerald-400/15 px-4 py-3 text-sm font-semibold text-emerald-100">
                  <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-300" aria-hidden="true" />
                  <span>100% open local control.</span>
                </div>
              </div>
            </div>
          </div>
        </RevealOnScroll>
      </div>
    </section>
  );
};
