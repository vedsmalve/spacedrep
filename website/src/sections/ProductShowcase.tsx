import React, { useState } from 'react';
import { Check, Monitor, Smartphone, Tablet } from 'lucide-react';
import { DeviceFrame } from '../components/DeviceFrame';
import { RevealOnScroll } from '../components/RevealOnScroll';
import { SHOWCASE_TABS, ShowcaseDeviceForm } from '../data/showcase';

function formIcon(form: ShowcaseDeviceForm) {
  if (form === 'phone') return <Smartphone className="h-3.5 w-3.5" aria-hidden="true" />;
  if (form === 'foldable') return <Monitor className="h-3.5 w-3.5" aria-hidden="true" />;
  return <Tablet className="h-3.5 w-3.5" aria-hidden="true" />;
}

export const ProductShowcase: React.FC = () => {
  const [activeTabId, setActiveTabId] = useState<string>(SHOWCASE_TABS[0].id);
  const [selectedVariantByTab, setSelectedVariantByTab] = useState<Record<string, string>>({});

  const activeTab = SHOWCASE_TABS.find((t) => t.id === activeTabId) ?? SHOWCASE_TABS[0];
  const variantId = selectedVariantByTab[activeTab.id] ?? activeTab.variants[0].id;
  const activeVariant =
    activeTab.variants.find((v) => v.id === variantId) ?? activeTab.variants[0];

  return (
    <section
      id="showcase"
      className="scroll-mt-16 border-b border-slate-200/80 bg-white py-20 sm:py-24 dark:border-slate-800/80 dark:bg-[#0B101B]"
    >
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <RevealOnScroll>
          <div className="mx-auto max-w-2xl text-center">
            <span className="text-xs font-bold uppercase tracking-widest text-indigo-600 dark:text-sky-400">
              Product Showcase
            </span>
            <h2 className="mt-3 text-3xl font-extrabold tracking-tight text-slate-900 sm:text-4xl dark:text-white">
              Inside the real SpacedRep interface
            </h2>
            <p className="mt-4 text-base text-slate-600 dark:text-slate-300">
              Every preview below is a genuine capture from the SpacedRep Android application across phones,
              landscape layouts, tablets, and foldable postures.
            </p>
          </div>
        </RevealOnScroll>

        {/* Interactive Tab Selector */}
        <div className="mt-10 flex justify-start overflow-x-auto pb-2 sm:justify-center">
          <div
            role="tablist"
            aria-label="SpacedRep screens"
            className="inline-flex gap-1.5 rounded-2xl border border-slate-200 bg-slate-100/90 p-1.5 dark:border-slate-800 dark:bg-slate-900/90"
          >
            {SHOWCASE_TABS.map((tab) => {
              const selected = tab.id === activeTab.id;
              return (
                <button
                  key={tab.id}
                  type="button"
                  role="tab"
                  aria-selected={selected}
                  aria-controls={`showcase-panel-${tab.id}`}
                  onClick={() => setActiveTabId(tab.id)}
                  className={`min-h-10 shrink-0 rounded-xl px-4 py-2 text-xs font-semibold transition-all sm:text-sm ${
                    selected
                      ? 'bg-white text-indigo-700 shadow-sm dark:bg-indigo-500/20 dark:text-sky-300 dark:ring-1 dark:ring-indigo-400/35'
                      : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-100'
                  }`}
                >
                  {tab.shortTitle}
                </button>
              );
            })}
          </div>
        </div>

        {/* Active Panel */}
        <div
          id={`showcase-panel-${activeTab.id}`}
          role="tabpanel"
          aria-label={activeTab.title}
          className="mt-8 rounded-3xl border border-slate-200 bg-slate-50/75 p-6 sm:p-8 lg:p-10 dark:border-slate-800 dark:bg-[#111827]/80"
        >
          <div className="grid items-center gap-10 lg:grid-cols-12">
            {/* Explanation + Highlights */}
            <div className="lg:col-span-5">
              <h3 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white">
                {activeTab.title}
              </h3>
              <p className="mt-3 text-sm leading-relaxed text-slate-600 sm:text-base dark:text-slate-300">
                {activeTab.subtitle}
              </p>

              <ul className="mt-6 space-y-3">
                {activeTab.highlights.map((pt) => (
                  <li key={pt} className="flex items-start gap-2.5 text-sm text-slate-700 dark:text-slate-200">
                    <span className="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-indigo-600/12 text-indigo-600 dark:bg-sky-400/15 dark:text-sky-400">
                      <Check className="h-3.5 w-3.5" aria-hidden="true" />
                    </span>
                    <span>{pt}</span>
                  </li>
                ))}
              </ul>

              {activeTab.variants.length > 1 && (
                <div className="mt-7 border-t border-slate-200 pt-5 dark:border-slate-800">
                  <span className="block text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">
                    Switch View Capture
                  </span>
                  <div className="mt-2.5 flex flex-wrap gap-2">
                    {activeTab.variants.map((variant) => {
                      const isCurrent = variant.id === activeVariant.id;
                      return (
                        <button
                          key={variant.id}
                          type="button"
                          onClick={() =>
                            setSelectedVariantByTab((prev) => ({ ...prev, [activeTab.id]: variant.id }))
                          }
                          className={`inline-flex min-h-10 items-center gap-1.5 rounded-xl px-3.5 py-1.5 text-xs font-semibold transition-colors ${
                            isCurrent
                              ? 'bg-indigo-600 text-white dark:bg-indigo-500'
                              : 'border border-slate-200 bg-white text-slate-700 hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-300 dark:hover:bg-slate-800'
                          }`}
                        >
                          {formIcon(variant.formFactor)}
                          {variant.label}
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}
            </div>

            {/* Real Screenshot Preview Stage */}
            <div className="flex min-h-[380px] items-center justify-center lg:col-span-7">
              <DeviceFrame
                key={activeVariant.id}
                src={activeVariant.imageSrc}
                alt={activeVariant.imageAlt}
                formFactor={activeVariant.formFactor}
                caption={activeVariant.captureNote}
              />
            </div>
          </div>
        </div>
      </div>
    </section>
  );
};
