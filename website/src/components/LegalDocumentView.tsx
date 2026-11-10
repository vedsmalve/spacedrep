import React from 'react';
import { ArrowLeft, AlertTriangle, Mail } from 'lucide-react';
import { LegalSectionItem, PRIVACY_POLICY_DRAFT, TERMS_OF_USE_DRAFT } from '../data/legal';
import { ActiveRoute } from './Navbar';

interface LegalDocumentViewProps {
  route: Exclude<ActiveRoute, 'home' | 'not-found'>;
  onBackHome: () => void;
  onSwitchRoute: (route: ActiveRoute) => void;
}

export const LegalDocumentView: React.FC<LegalDocumentViewProps> = ({
  route,
  onBackHome,
  onSwitchRoute,
}) => {
  if (route === 'about') {
    return (
      <section className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8">
        <button
          type="button"
          onClick={onBackHome}
          className="inline-flex min-h-10 items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 transition-colors hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200 dark:hover:bg-slate-800"
        >
          <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          Back to Overview
        </button>

        <div className="mt-6 rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8 dark:border-slate-800 dark:bg-[#111827]">
          <h1 className="text-3xl font-extrabold tracking-tight text-slate-900 dark:text-white">
            About SpacedRep
          </h1>
          <p className="mt-3 text-base leading-relaxed text-slate-600 dark:text-slate-300">
            SpacedRep is an independent, free, offline-first Android application built to help students and lifelong
            learners organise topics, schedule revisions using the 21-parameter FSRS-6 model, and track study habits
            privately on their own device.
          </p>

          <div className="mt-6 grid gap-4 sm:grid-cols-2">
            <div className="rounded-2xl border border-slate-200 bg-slate-50 p-5 dark:border-slate-800 dark:bg-slate-900/60">
              <h2 className="text-base font-bold text-slate-900 dark:text-white">Our Commitment</h2>
              <p className="mt-2 text-sm leading-relaxed text-slate-600 dark:text-slate-300">
                No advertisements, no paid subscriptions, no premium gates, no donation prompts, and no remote tracking
                servers. Study materials remain locally in your device’s Room SQLite database and portable JSON
                backups created by you.
              </p>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-slate-50 p-5 dark:border-slate-800 dark:bg-slate-900/60">
              <h2 className="text-base font-bold text-slate-900 dark:text-white">Developer &amp; Contact</h2>
              <ul className="mt-2 space-y-1.5 text-sm text-slate-600 dark:text-slate-300">
                <li>Developed by Ved</li>
                <li>Made with Love in India</li>
                <li>Dedicated to all lifelong learners.</li>
                <li className="pt-1">
                  <a
                    href="mailto:vedsmalve@yahoo.com"
                    className="inline-flex items-center gap-1.5 font-semibold text-indigo-600 hover:underline dark:text-sky-400"
                  >
                    <Mail className="h-4 w-4" aria-hidden="true" />
                    vedsmalve@yahoo.com
                  </a>
                </li>
              </ul>
            </div>
          </div>

          <div className="mt-6 flex flex-wrap gap-3 border-t border-slate-200 pt-5 dark:border-slate-800">
            <button
              type="button"
              onClick={() => onSwitchRoute('privacy')}
              className="min-h-10 rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
            >
              Read Draft Privacy Policy
            </button>
            <button
              type="button"
              onClick={() => onSwitchRoute('terms')}
              className="min-h-10 rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
            >
              Read Draft Terms of Use
            </button>
          </div>
        </div>
      </section>
    );
  }

  const isPrivacy = route === 'privacy';
  const title = isPrivacy ? 'Privacy Policy (Draft)' : 'Terms of Use (Draft)';
  const sections: LegalSectionItem[] = isPrivacy ? PRIVACY_POLICY_DRAFT : TERMS_OF_USE_DRAFT;

  return (
    <section className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <button
          type="button"
          onClick={onBackHome}
          className="inline-flex min-h-10 items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 transition-colors hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200 dark:hover:bg-slate-800"
        >
          <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          Back to Overview
        </button>

        <button
          type="button"
          onClick={() => onSwitchRoute(isPrivacy ? 'terms' : 'privacy')}
          className="min-h-10 rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 transition-colors hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200 dark:hover:bg-slate-800"
        >
          View {isPrivacy ? 'Terms of Use (Draft)' : 'Privacy Policy (Draft)'}
        </button>
      </div>

      <div
        role="note"
        className="mt-6 flex items-start gap-3 rounded-2xl border border-amber-300 bg-amber-50 p-4 text-sm text-amber-950 dark:border-amber-700/60 dark:bg-amber-950/40 dark:text-amber-200"
      >
        <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-amber-600 dark:text-amber-400" aria-hidden="true" />
        <div>
          <strong className="font-semibold">Pre-Publication Draft Notice:</strong> This draft document reflects
          SpacedRep&apos;s current offline Android implementation and is prepared locally inside this website project.
          Review and verify governing details before publishing live or linking from a public app listing.
        </div>
      </div>

      <div className="mt-6 rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8 dark:border-slate-800 dark:bg-[#111827]">
        <h1 className="text-3xl font-extrabold tracking-tight text-slate-900 dark:text-white">{title}</h1>
        <p className="mt-2 text-sm text-slate-500 dark:text-slate-400">
          Application: SpacedRep (<code className="text-xs">com.spacedrep.app</code>) &middot; Developer: Ved &middot;
          Contact:{' '}
          <a href="mailto:vedsmalve@yahoo.com" className="text-indigo-600 hover:underline dark:text-sky-400">
            vedsmalve@yahoo.com
          </a>
        </p>

        <div className="mt-6 space-y-5">
          {sections.map((sec) => (
            <article
              key={sec.heading}
              className="rounded-2xl border border-slate-200/80 bg-slate-50/70 p-5 dark:border-slate-800 dark:bg-slate-900/50"
            >
              <h2 className="text-base font-bold text-indigo-700 dark:text-sky-400">{sec.heading}</h2>
              <p className="mt-2 text-sm leading-relaxed text-slate-700 dark:text-slate-300">{sec.body}</p>
            </article>
          ))}
        </div>
      </div>
    </section>
  );
};
