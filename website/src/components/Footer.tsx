import React from 'react';
import { Mail } from 'lucide-react';
import { SpacedRepLogoMark } from '../assets/SpacedRepLogo';
import { ActiveRoute } from './Navbar';

interface FooterProps {
  onNavigateRoute: (route: ActiveRoute, sectionId?: string) => void;
}

export const Footer: React.FC<FooterProps> = ({ onNavigateRoute }) => {
  return (
    <footer className="border-t border-slate-200 bg-white dark:border-slate-800 dark:bg-[#080B13]">
      <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="grid gap-10 sm:grid-cols-2 lg:grid-cols-4">
          <div className="lg:col-span-2">
            <a
              href="#top"
              onClick={(e) => {
                e.preventDefault();
                onNavigateRoute('home', 'top');
              }}
              className="inline-flex items-center gap-2.5"
            >
              <SpacedRepLogoMark size={32} />
              <span className="text-lg font-bold text-slate-900 dark:text-white">SpacedRep</span>
            </a>
            <p className="mt-3 max-w-md text-sm leading-relaxed text-slate-600 dark:text-slate-400">
              An independent, free, offline-first spaced repetition and study-management Android application powered by
              the FSRS-6 scheduling algorithm.
            </p>
            <p className="mt-3 text-xs font-medium text-slate-500 dark:text-slate-400">
              No advertisements &middot; No paid subscriptions &middot; No premium gates &middot; No donation prompts
            </p>
          </div>

          <div>
            <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-900 dark:text-slate-100">
              Explore
            </h3>
            <ul className="mt-3 space-y-2 text-sm">
              {[
                { label: 'Product Showcase', id: 'showcase' },
                { label: 'Verified Features', id: 'features' },
                { label: 'How FSRS Works', id: 'how-it-works' },
                { label: 'Free Philosophy', id: 'philosophy' },
                { label: 'FAQ', id: 'faq' },
              ].map((link) => (
                <li key={link.id}>
                  <button
                    type="button"
                    onClick={() => onNavigateRoute('home', link.id)}
                    className="min-h-8 text-slate-600 transition-colors hover:text-indigo-600 dark:text-slate-400 dark:hover:text-sky-400"
                  >
                    {link.label}
                  </button>
                </li>
              ))}
            </ul>
          </div>

          <div>
            <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-900 dark:text-slate-100">
              Legal &amp; Contact
            </h3>
            <ul className="mt-3 space-y-2 text-sm">
              <li>
                <button
                  type="button"
                  onClick={() => onNavigateRoute('about')}
                  className="min-h-8 text-slate-600 transition-colors hover:text-indigo-600 dark:text-slate-400 dark:hover:text-sky-400"
                >
                  About SpacedRep
                </button>
              </li>
              <li>
                <button
                  type="button"
                  onClick={() => onNavigateRoute('privacy')}
                  className="min-h-8 text-slate-600 transition-colors hover:text-indigo-600 dark:text-slate-400 dark:hover:text-sky-400"
                >
                  Privacy Policy (Draft)
                </button>
              </li>
              <li>
                <button
                  type="button"
                  onClick={() => onNavigateRoute('terms')}
                  className="min-h-8 text-slate-600 transition-colors hover:text-indigo-600 dark:text-slate-400 dark:hover:text-sky-400"
                >
                  Terms of Use (Draft)
                </button>
              </li>
              <li>
                <a
                  href="mailto:vedsmalve@yahoo.com"
                  className="inline-flex min-h-8 items-center gap-1.5 font-medium text-indigo-600 hover:underline dark:text-sky-400"
                >
                  <Mail className="h-3.5 w-3.5" aria-hidden="true" />
                  Contact: vedsmalve@yahoo.com
                </a>
              </li>
            </ul>
          </div>
        </div>

        <div className="mt-10 flex flex-col items-start justify-between gap-3 border-t border-slate-200 pt-6 text-xs text-slate-500 sm:flex-row sm:items-center dark:border-slate-800 dark:text-slate-400">
          <p>Developed by Ved &middot; Made with Love in India &middot; Dedicated to all lifelong learners.</p>
          <p>Pre-publication legal notices require independent review before live hosting.</p>
        </div>
      </div>
    </footer>
  );
};
