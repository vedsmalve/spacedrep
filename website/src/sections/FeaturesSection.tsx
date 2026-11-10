import React, { useState } from 'react';
import { BarChart3, Brain, FolderKanban, Palette } from 'lucide-react';
import { RevealOnScroll } from '../components/RevealOnScroll';
import { FEATURE_GROUPS, THEME_PRESETS } from '../data/features';

function groupIcon(id: string) {
  switch (id) {
    case 'scheduling':
      return <Brain className="h-5 w-5" aria-hidden="true" />;
    case 'organization':
      return <FolderKanban className="h-5 w-5" aria-hidden="true" />;
    case 'analytics':
      return <BarChart3 className="h-5 w-5" aria-hidden="true" />;
    default:
      return <Palette className="h-5 w-5" aria-hidden="true" />;
  }
}

export const FeaturesSection: React.FC = () => {
  const [selectedPresetId, setSelectedPresetId] = useState<string>('productive');
  const [previewDark, setPreviewDark] = useState<boolean>(true);

  const selectedPreset =
    THEME_PRESETS.find((p) => p.id === selectedPresetId) ?? THEME_PRESETS[0];
  const palette = previewDark ? selectedPreset.dark : selectedPreset.light;

  return (
    <section
      id="features"
      className="scroll-mt-16 border-b border-slate-200/80 bg-slate-50 py-20 sm:py-24 dark:border-slate-800/80 dark:bg-[#090D16]"
    >
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <RevealOnScroll>
          <div className="max-w-2xl">
            <span className="text-xs font-bold uppercase tracking-widest text-indigo-600 dark:text-sky-400">
              Verified Capabilities
            </span>
            <h2 className="mt-3 text-3xl font-extrabold tracking-tight text-slate-900 sm:text-4xl dark:text-white">
              Everything essential for durable study—grouped clearly
            </h2>
            <p className="mt-4 text-base text-slate-600 dark:text-slate-300">
              Every capability listed below corresponds directly to working, implemented functionality in the SpacedRep
              Android app.
            </p>
          </div>
        </RevealOnScroll>

        {/* Four Organized Feature Categories */}
        <div className="mt-12 grid gap-8 lg:grid-cols-2">
          {FEATURE_GROUPS.map((group, idx) => (
            <RevealOnScroll key={group.id} delayMs={idx * 60}>
              <article className="flex h-full flex-col rounded-3xl border border-slate-200 bg-white p-6 shadow-xs transition-shadow hover:shadow-md sm:p-7 dark:border-slate-800 dark:bg-[#111827]">
                <div className="flex items-start gap-3.5">
                  <div
                    className="flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl text-white shadow-sm"
                    style={{ backgroundColor: group.accentHex }}
                  >
                    {groupIcon(group.id)}
                  </div>
                  <div>
                    <span className="text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
                      {group.eyebrow}
                    </span>
                    <h3 className="text-xl font-bold text-slate-900 dark:text-white">{group.title}</h3>
                  </div>
                </div>

                <p className="mt-3 text-sm leading-relaxed text-slate-600 dark:text-slate-300">{group.summary}</p>

                <div className="mt-6 grid gap-4 border-t border-slate-100 pt-5 sm:grid-cols-2 dark:border-slate-800">
                  {group.items.map((item) => (
                    <div
                      key={item.title}
                      className="rounded-2xl border border-slate-200/70 bg-slate-50/75 p-4 dark:border-slate-800/90 dark:bg-slate-900/45"
                    >
                      <h4 className="text-sm font-bold text-slate-900 dark:text-slate-100">{item.title}</h4>
                      <p className="mt-1.5 text-xs leading-relaxed text-slate-600 dark:text-slate-400">
                        {item.description}
                      </p>
                    </div>
                  ))}
                </div>
              </article>
            </RevealOnScroll>
          ))}
        </div>

        {/* Interactive 8-Theme Palette Switcher matching ThemeTokens.kt */}
        <RevealOnScroll className="mt-12">
          <div className="rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8 dark:border-slate-800 dark:bg-[#111827]">
            <div className="grid items-center gap-8 lg:grid-cols-12">
              <div className="lg:col-span-6">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <span className="text-xs font-bold uppercase tracking-wider text-indigo-600 dark:text-sky-400">
                      Interactive Theme Palette Explorer
                    </span>
                    <h3 className="mt-1 text-xl font-bold text-slate-900 dark:text-white">
                      Try SpacedRep&apos;s 8 Built-In Color Presets
                    </h3>
                  </div>
                  <div className="inline-flex rounded-xl border border-slate-200 bg-slate-100 p-1 dark:border-slate-700 dark:bg-slate-900">
                    <button
                      type="button"
                      onClick={() => setPreviewDark(false)}
                      className={`min-h-8 rounded-lg px-3 text-xs font-semibold ${
                        !previewDark
                          ? 'bg-white text-slate-900 shadow-xs dark:bg-slate-700 dark:text-white'
                          : 'text-slate-600 dark:text-slate-400'
                      }`}
                    >
                      Light
                    </button>
                    <button
                      type="button"
                      onClick={() => setPreviewDark(true)}
                      className={`min-h-8 rounded-lg px-3 text-xs font-semibold ${
                        previewDark
                          ? 'bg-slate-900 text-white shadow-xs dark:bg-indigo-500'
                          : 'text-slate-600 dark:text-slate-400'
                      }`}
                    >
                      Dark
                    </button>
                  </div>
                </div>

                <p className="mt-2 text-xs text-slate-500 dark:text-slate-400">
                  Interactive palette swatch illustration built from SpacedRep&apos;s actual ThemeTokens.kt values (all
                  8 presets are unlocked free inside Settings).
                </p>

                <div className="mt-5 grid grid-cols-2 gap-2.5 sm:grid-cols-4">
                  {THEME_PRESETS.map((preset) => {
                    const pColors = previewDark ? preset.dark : preset.light;
                    const active = preset.id === selectedPreset.id;
                    return (
                      <button
                        key={preset.id}
                        type="button"
                        onClick={() => setSelectedPresetId(preset.id)}
                        className={`flex min-h-12 flex-col items-start rounded-xl border p-2.5 text-left transition-all ${
                          active
                            ? 'border-indigo-600 ring-2 ring-indigo-500/25 dark:border-sky-400 dark:ring-sky-400/25'
                            : 'border-slate-200 hover:border-slate-300 dark:border-slate-700 dark:hover:border-slate-600'
                        }`}
                      >
                        <div className="flex items-center gap-1.5">
                          <span
                            className="h-3.5 w-3.5 rounded-full border border-black/15"
                            style={{ backgroundColor: pColors.bg }}
                          />
                          <span
                            className="h-3.5 w-3.5 rounded-full"
                            style={{ backgroundColor: pColors.primary }}
                          />
                          <span
                            className="h-3.5 w-3.5 rounded-full"
                            style={{ backgroundColor: pColors.secondary }}
                          />
                        </div>
                        <span className="mt-1.5 text-xs font-bold text-slate-800 dark:text-slate-100">
                          {preset.name}
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Stylized Token Preview Card */}
              <div className="lg:col-span-6">
                <div
                  className="rounded-2xl border p-5 transition-colors"
                  style={{
                    backgroundColor: palette.bg,
                    borderColor: palette.border,
                    color: palette.text,
                  }}
                >
                  <div className="flex items-center justify-between gap-3">
                    <div>
                      <span className="text-[11px] font-bold uppercase tracking-wider" style={{ color: palette.primary }}>
                        {selectedPreset.name} ({previewDark ? 'Dark' : 'Light'})
                      </span>
                      <p className="text-xs opacity-75">{selectedPreset.tagline}</p>
                    </div>
                    <div className="flex gap-1" aria-hidden="true">
                      {[0.25, 0.45, 0.72, 1].map((op, i) => (
                        <span
                          key={i}
                          className="h-3.5 w-3.5 rounded-xs"
                          style={{ backgroundColor: palette.primary, opacity: op }}
                        />
                      ))}
                    </div>
                  </div>

                  <div
                    className="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-xl border p-4"
                    style={{
                      backgroundColor: palette.surface,
                      borderColor: palette.border,
                    }}
                  >
                    <div>
                      <div className="text-sm font-bold">FSRS Memory Consolidation</div>
                      <div className="mt-1 flex items-center gap-2 text-xs">
                        <span
                          className="rounded-md px-2 py-0.5 font-semibold"
                          style={{
                            backgroundColor: `${palette.secondary}22`,
                            color: palette.secondary,
                          }}
                        >
                          Mastered
                        </span>
                        <span className="opacity-70">Due today</span>
                      </div>
                    </div>
                    <span
                      className="rounded-xl px-4 py-2 text-xs font-bold shadow-xs"
                      style={{
                        backgroundColor: palette.primary,
                        color: previewDark && (selectedPreset.id === 'minimal' || selectedPreset.id === 'matrix' || selectedPreset.id === 'ocean' || selectedPreset.id === 'forest' || selectedPreset.id === 'sunset' || selectedPreset.id === 'amoled') ? '#090D16' : '#FFFFFF',
                      }}
                    >
                      Review
                    </span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </RevealOnScroll>
      </div>
    </section>
  );
};
