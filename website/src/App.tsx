import React, { useCallback, useEffect, useState } from 'react';
import { ArrowLeft } from 'lucide-react';
import { Footer } from './components/Footer';
import { LegalDocumentView } from './components/LegalDocumentView';
import { ActiveRoute, Navbar } from './components/Navbar';
import { DeveloperSection } from './sections/DeveloperSection';
import { DownloadSection } from './sections/DownloadSection';
import { FaqSection } from './sections/FaqSection';
import { FeaturesSection } from './sections/FeaturesSection';
import { HeroSection } from './sections/HeroSection';
import { HowItWorksSection } from './sections/HowItWorksSection';
import { PhilosophySection } from './sections/PhilosophySection';
import { ProductShowcase } from './sections/ProductShowcase';

function resolveRouteFromLocation(): ActiveRoute {
  if (typeof window === 'undefined') return 'home';
  const path = window.location.pathname.replace(/\/+$/, '') || '/';
  if (path === '/' || path === '/index.html') return 'home';
  if (path === '/privacy' || path === '/privacy-policy') return 'privacy';
  if (path === '/terms' || path === '/terms-of-use') return 'terms';
  if (path === '/about') return 'about';
  return 'not-found';
}

export const App: React.FC = () => {
  const [theme, setTheme] = useState<'light' | 'dark'>(() => {
    if (typeof document !== 'undefined') {
      return document.documentElement.classList.contains('dark') ? 'dark' : 'light';
    }
    return 'dark';
  });

  const [activeRoute, setActiveRoute] = useState<ActiveRoute>(resolveRouteFromLocation);

  useEffect(() => {
    const root = document.documentElement;
    if (theme === 'dark') {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
    try {
      localStorage.setItem('spacedrep-web-theme', theme);
    } catch {
      // ignore storage errors in restricted environments
    }
  }, [theme]);

  useEffect(() => {
    const handlePop = () => {
      setActiveRoute(resolveRouteFromLocation());
    };
    window.addEventListener('popstate', handlePop);
    return () => window.removeEventListener('popstate', handlePop);
  }, []);

  useEffect(() => {
    const titles: Record<ActiveRoute, string> = {
      home: 'SpacedRep — Remember more. Revise smarter. Learn for life.',
      privacy: 'Privacy Policy — SpacedRep',
      terms: 'Terms of Use — SpacedRep',
      about: 'About — SpacedRep',
      'not-found': 'Page Not Found — SpacedRep',
    };
    document.title = titles[activeRoute];
  }, [activeRoute]);

  const scrollToSection = useCallback((sectionId: string) => {
    const prefersReduced =
      typeof window !== 'undefined' &&
      (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false);

    if (sectionId === 'top') {
      window.scrollTo({ top: 0, behavior: prefersReduced ? 'auto' : 'smooth' });
      return;
    }

    const target = document.getElementById(sectionId);
    if (target) {
      target.scrollIntoView({ behavior: prefersReduced ? 'auto' : 'smooth', block: 'start' });
    }
  }, []);

  const handleNavigateRoute = useCallback(
    (route: ActiveRoute, sectionId?: string) => {
      const targetUrl =
        route === 'home'
          ? sectionId && sectionId !== 'top'
            ? `/#${sectionId}`
            : '/'
          : route === 'privacy'
            ? '/privacy'
            : route === 'terms'
              ? '/terms'
              : route === 'about'
                ? '/about'
                : '/404';

      if (window.location.pathname + window.location.hash !== targetUrl) {
        window.history.pushState({}, '', targetUrl);
      }

      setActiveRoute(route);

      if (route === 'home') {
        if (sectionId) {
          window.requestAnimationFrame(() => {
            window.setTimeout(() => scrollToSection(sectionId), 30);
          });
        } else {
          window.scrollTo({ top: 0, behavior: 'instant' as ScrollBehavior });
        }
      } else {
        window.scrollTo({ top: 0, behavior: 'instant' as ScrollBehavior });
      }
    },
    [scrollToSection]
  );

  return (
    <div className="flex min-h-screen flex-col">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-50 focus:rounded-xl focus:bg-indigo-600 focus:px-4 focus:py-2 focus:text-sm focus:font-semibold focus:text-white"
      >
        Skip to main content
      </a>

      <Navbar
        theme={theme}
        onToggleTheme={() => setTheme((prev) => (prev === 'dark' ? 'light' : 'dark'))}
        activeRoute={activeRoute}
        onNavigateRoute={handleNavigateRoute}
      />

      <main id="main-content" className="flex-1">
        {activeRoute === 'home' && (
          <>
            <HeroSection onScrollToSection={scrollToSection} />
            <DownloadSection />
            <ProductShowcase />
            <FeaturesSection />
            <HowItWorksSection />
            <PhilosophySection />
            <DeveloperSection />
            <FaqSection />
          </>
        )}

        {(activeRoute === 'privacy' || activeRoute === 'terms' || activeRoute === 'about') && (
          <LegalDocumentView
            route={activeRoute}
            onBackHome={() => handleNavigateRoute('home', 'top')}
            onSwitchRoute={(next) => handleNavigateRoute(next)}
          />
        )}

        {activeRoute === 'not-found' && (
          <section className="mx-auto flex max-w-2xl flex-col items-center px-4 py-24 text-center sm:px-6">
            <span className="rounded-full border border-indigo-200 bg-indigo-50 px-3 py-1 text-xs font-bold uppercase tracking-widest text-indigo-700 dark:border-indigo-500/30 dark:bg-indigo-500/15 dark:text-sky-300">
              404
            </span>
            <h1 className="mt-4 text-3xl font-extrabold tracking-tight text-slate-900 sm:text-4xl dark:text-white">
              Page not found
            </h1>
            <p className="mt-3 text-base text-slate-600 dark:text-slate-300">
              The page you requested does not exist on the SpacedRep introduction site.
            </p>
            <button
              type="button"
              onClick={() => handleNavigateRoute('home', 'top')}
              className="mt-7 inline-flex min-h-11 items-center gap-2 rounded-2xl bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-indigo-700 dark:bg-indigo-500 dark:hover:bg-indigo-400"
            >
              <ArrowLeft className="h-4 w-4" aria-hidden="true" />
              Return to SpacedRep Overview
            </button>
          </section>
        )}
      </main>

      <Footer onNavigateRoute={handleNavigateRoute} />
    </div>
  );
};

export default App;
