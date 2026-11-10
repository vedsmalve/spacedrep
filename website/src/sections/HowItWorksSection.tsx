import React from 'react';
import { FsrsInteractiveDemo } from '../components/FsrsInteractiveDemo';
import { RevealOnScroll } from '../components/RevealOnScroll';

const WORKFLOW_STEPS = [
  {
    step: '01',
    title: 'Add a topic you want to learn',
    body: 'Enter a topic name, optionally assign a Project and reference notes, and either start fresh today or anchor "Date last revised" to a previous study date.',
  },
  {
    step: '02',
    title: 'Review the topic when it becomes due',
    body: 'Overdue and due-today topics surface cleanly on your Home dashboard and monthly Calendar so you know exactly what needs attention each day.',
  },
  {
    step: '03',
    title: 'Rate your recall honestly',
    body: 'After recalling the concept, choose Relearn, Hard, Good, or Easy. Each button previews the resulting day interval computed for that topic.',
  },
  {
    step: '04',
    title: 'Let FSRS-6 calculate your next date',
    body: 'Using 21 parameters tuned around memory Stability (S) and Difficulty (D), SpacedRep updates the next review date aligned to your Target Retention (80%–95%).',
  },
  {
    step: '05',
    title: 'Repeat and build steady retention',
    body: 'Successful reviews progressively expand intervals across Unseen, Learning, Developing, and Mastered stages while keeping tough lapsed cards in focus.',
  },
];

export const HowItWorksSection: React.FC = () => {
  return (
    <section
      id="how-it-works"
      className="scroll-mt-16 border-b border-slate-200/80 bg-white py-20 sm:py-24 dark:border-slate-800/80 dark:bg-[#0B101B]"
    >
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="grid items-start gap-12 lg:grid-cols-12">
          {/* Sequence */}
          <div className="lg:col-span-6">
            <RevealOnScroll>
              <span className="text-xs font-bold uppercase tracking-widest text-indigo-600 dark:text-sky-400">
                How It Works
              </span>
              <h2 className="mt-3 text-3xl font-extrabold tracking-tight text-slate-900 sm:text-4xl dark:text-white">
                Structured revision without guesswork
              </h2>
              <p className="mt-4 text-base leading-relaxed text-slate-600 dark:text-slate-300">
                SpacedRep applies the FSRS-6 (Free Spaced Repetition Scheduler) model as a structured study planner—helping
                you revisit topics shortly before forgetting sets in rather than cramming indiscriminately.
              </p>
            </RevealOnScroll>

            <ol className="mt-8 space-y-4">
              {WORKFLOW_STEPS.map((item, idx) => (
                <RevealOnScroll key={item.step} delayMs={idx * 45}>
                  <li className="flex gap-4 rounded-2xl border border-slate-200/80 bg-slate-50/75 p-4 dark:border-slate-800 dark:bg-slate-900/50">
                    <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-indigo-600 text-xs font-bold tabular-nums text-white dark:bg-indigo-500">
                      {item.step}
                    </span>
                    <div>
                      <h3 className="text-base font-bold text-slate-900 dark:text-white">{item.title}</h3>
                      <p className="mt-1 text-sm leading-relaxed text-slate-600 dark:text-slate-300">{item.body}</p>
                    </div>
                  </li>
                </RevealOnScroll>
              ))}
            </ol>
          </div>

          {/* Interactive Algorithm Demonstration */}
          <div className="lg:sticky lg:top-24 lg:col-span-6">
            <RevealOnScroll delayMs={100}>
              <FsrsInteractiveDemo />
              <p className="mt-4 text-xs leading-relaxed text-slate-500 dark:text-slate-400">
                Why FSRS? Fixed intervals treat every subject identically. FSRS adapts intervals dynamically based on
                topic difficulty and actual elapsed time between revisions. As an educational aid, SpacedRep helps
                organise study timing and does not replace active practice or guarantee examination results.
              </p>
            </RevealOnScroll>
          </div>
        </div>
      </div>
    </section>
  );
};
