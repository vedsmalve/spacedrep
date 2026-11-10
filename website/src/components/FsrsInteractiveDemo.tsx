import React, { useMemo, useState } from 'react';
import { RotateCcw, Sparkles } from 'lucide-react';

/**
 * Interactive educational illustration running the exact FSRS-6 parameter set verified
 * inside SpacedRep's Android FsrsWeights.kt & FsrsEngine.kt so learners can observe
 * how Recall Grades (Relearn / Hard / Good / Easy) and Target Retention affect intervals.
 * Clearly labeled as an interactive simulation—never presented as an app screenshot.
 */

const W = [
  0.2172, 1.1771, 3.2602, 16.1507, 7.0114, 0.57, 2.0966, 0.0069, 1.5261, 0.112,
  1.0178, 1.849, 0.1133, 0.3127, 2.2934, 0.2191, 3.0004, 0.7536, 0.3332, 0.1437, 0.2,
];

const FACTOR = 19 / 81;
const DECAY = -W[20];

type RatingCode = 1 | 2 | 3 | 4;

interface SimState {
  stability: number;
  difficulty: number;
  reviewCount: number;
  totalDaysElapsed: number;
  lastScheduledDays: number;
  history: { step: number; grade: string; scheduledDays: number }[];
}

const INITIAL_STATE: SimState = {
  stability: 0,
  difficulty: 0,
  reviewCount: 0,
  totalDaysElapsed: 0,
  lastScheduledDays: 0,
  history: [],
};

function clamp(v: number, min: number, max: number) {
  return Math.max(min, Math.min(max, v));
}

function nextInterval(stability: number, targetRetention: number, maxInterval = 36500): number {
  const raw = (stability / FACTOR) * (Math.pow(targetRetention, 1 / DECAY) - 1);
  return Math.max(1, Math.min(maxInterval, Math.round(raw)));
}

function stepFsrs(state: SimState, rating: RatingCode, targetRetention: number): SimState {
  const isFirst = state.reviewCount === 0 || state.stability <= 0;
  let newS: number;
  let newD: number;

  if (isFirst) {
    newS = W[rating - 1];
    newD = clamp(W[4] - Math.exp(W[5] * (rating - 1)) + 1, 1, 10);
  } else {
    const elapsedDays = Math.max(1, state.lastScheduledDays);
    const retrievability = Math.pow(1 + FACTOR * (elapsedDays / Math.max(0.1, state.stability)), DECAY);
    const d0Good = clamp(W[4] - Math.exp(W[5] * 2) + 1, 1, 10);
    const nextDLinear = state.difficulty - W[6] * (rating - 3);
    newD = clamp(W[7] * d0Good + (1 - W[7]) * nextDLinear, 1, 10);

    if (rating === 1) {
      newS =
        W[11] *
        Math.pow(newD, -W[12]) *
        (Math.pow(state.stability + 1, W[13]) - 1) *
        Math.exp(W[14] * (1 - retrievability));
    } else {
      const hardPenalty = rating === 2 ? W[15] : 1;
      const easyBonus = rating === 4 ? W[16] : 1;
      const gain =
        Math.exp(W[8]) *
        (11 - newD) *
        Math.pow(state.stability, -W[9]) *
        (Math.exp(W[10] * (1 - retrievability)) - 1) *
        hardPenalty *
        easyBonus;
      newS = state.stability * (1 + gain);
    }
  }

  newS = Math.max(0.1, newS);
  const days = rating === 1 && isFirst ? 0 : nextInterval(newS, targetRetention);
  const labels: Record<RatingCode, string> = { 1: 'Relearn', 2: 'Hard', 3: 'Good', 4: 'Easy' };

  return {
    stability: newS,
    difficulty: newD,
    reviewCount: state.reviewCount + 1,
    totalDaysElapsed: state.totalDaysElapsed + Math.max(1, state.lastScheduledDays),
    lastScheduledDays: Math.max(1, days),
    history: [
      ...state.history.slice(-4),
      { step: state.reviewCount + 1, grade: labels[rating], scheduledDays: days },
    ],
  };
}

function masteryStage(scheduledDays: number): { label: string; badgeClass: string } {
  if (scheduledDays > 21) {
    return {
      label: 'Mastered (> 21d)',
      badgeClass: 'bg-emerald-500/15 text-emerald-700 dark:text-emerald-300 border-emerald-500/30',
    };
  }
  if (scheduledDays >= 7) {
    return {
      label: 'Developing (7–21d)',
      badgeClass: 'bg-sky-500/15 text-sky-700 dark:text-sky-300 border-sky-500/30',
    };
  }
  if (scheduledDays >= 2) {
    return {
      label: 'Learning (2–6d)',
      badgeClass: 'bg-amber-500/15 text-amber-700 dark:text-amber-300 border-amber-500/30',
    };
  }
  return {
    label: 'Unseen (<= 1d)',
    badgeClass: 'bg-slate-500/15 text-slate-700 dark:text-slate-300 border-slate-500/30',
  };
}

const RATINGS: { code: RatingCode; label: string; hint: string; ringClass: string; textClass: string }[] = [
  {
    code: 1,
    label: 'Relearn',
    hint: 'Forgot or lapsed',
    ringClass: 'border-rose-500/35 hover:border-rose-500 hover:bg-rose-500/10',
    textClass: 'text-rose-600 dark:text-rose-400',
  },
  {
    code: 2,
    label: 'Hard',
    hint: 'Recalled with effort',
    ringClass: 'border-amber-500/35 hover:border-amber-500 hover:bg-amber-500/10',
    textClass: 'text-amber-600 dark:text-amber-400',
  },
  {
    code: 3,
    label: 'Good',
    hint: 'Steady optimal recall',
    ringClass: 'border-emerald-500/35 hover:border-emerald-500 hover:bg-emerald-500/10',
    textClass: 'text-emerald-600 dark:text-emerald-400',
  },
  {
    code: 4,
    label: 'Easy',
    hint: 'Instant recall',
    ringClass: 'border-blue-500/35 hover:border-blue-500 hover:bg-blue-500/10',
    textClass: 'text-blue-600 dark:text-blue-400',
  },
];

export const FsrsInteractiveDemo: React.FC = () => {
  const [sim, setSim] = useState<SimState>(INITIAL_STATE);
  const [retention, setRetention] = useState<number>(0.9);

  const previews = useMemo(() => {
    return {
      1: stepFsrs(sim, 1, retention).lastScheduledDays,
      2: stepFsrs(sim, 2, retention).lastScheduledDays,
      3: stepFsrs(sim, 3, retention).lastScheduledDays,
      4: stepFsrs(sim, 4, retention).lastScheduledDays,
    };
  }, [sim, retention]);

  const stage = masteryStage(sim.reviewCount === 0 ? 0 : sim.lastScheduledDays);

  return (
    <div className="rounded-3xl border border-slate-200 bg-white p-5 shadow-lg sm:p-7 dark:border-slate-800 dark:bg-[#111827]">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 pb-4 dark:border-slate-800">
        <div>
          <span className="inline-flex items-center gap-1.5 rounded-full border border-indigo-200 bg-indigo-50 px-2.5 py-0.5 text-[11px] font-semibold uppercase tracking-wide text-indigo-700 dark:border-indigo-500/30 dark:bg-indigo-500/15 dark:text-indigo-300">
            <Sparkles className="h-3 w-3" aria-hidden="true" />
            Interactive FSRS-6 Illustration
          </span>
          <h3 className="mt-2 text-lg font-bold text-slate-900 dark:text-slate-50">
            Dijkstra&apos;s Shortest Path
          </h3>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            Topic simulation using SpacedRep&apos;s actual 21 FSRS-6 parameters (not a device screenshot)
          </p>
        </div>

        <button
          type="button"
          onClick={() => setSim(INITIAL_STATE)}
          className="inline-flex min-h-10 items-center gap-1.5 rounded-xl border border-slate-200 px-3 py-1.5 text-xs font-semibold text-slate-700 transition-colors hover:bg-slate-100 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
        >
          <RotateCcw className="h-3.5 w-3.5" aria-hidden="true" />
          Reset Topic
        </button>
      </div>

      {/* Status readout */}
      <div className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-4">
        <div className="rounded-2xl border border-slate-200/80 bg-slate-50 p-3 dark:border-slate-800 dark:bg-slate-900/60">
          <div className="text-[11px] font-medium text-slate-500 dark:text-slate-400">Reviews</div>
          <div className="mt-0.5 text-lg font-bold tabular-nums text-slate-900 dark:text-slate-50">
            {sim.reviewCount}
          </div>
        </div>
        <div className="rounded-2xl border border-slate-200/80 bg-slate-50 p-3 dark:border-slate-800 dark:bg-slate-900/60">
          <div className="text-[11px] font-medium text-slate-500 dark:text-slate-400">Next Interval</div>
          <div className="mt-0.5 text-lg font-bold tabular-nums text-indigo-600 dark:text-sky-400">
            {sim.reviewCount === 0 ? 'Due now' : `${sim.lastScheduledDays}d`}
          </div>
        </div>
        <div className="rounded-2xl border border-slate-200/80 bg-slate-50 p-3 dark:border-slate-800 dark:bg-slate-900/60">
          <div className="text-[11px] font-medium text-slate-500 dark:text-slate-400">Stability (S)</div>
          <div className="mt-0.5 text-lg font-bold tabular-nums text-slate-900 dark:text-slate-50">
            {sim.reviewCount === 0 ? '—' : `${sim.stability.toFixed(1)}d`}
          </div>
        </div>
        <div className="rounded-2xl border border-slate-200/80 bg-slate-50 p-3 dark:border-slate-800 dark:bg-slate-900/60">
          <div className="text-[11px] font-medium text-slate-500 dark:text-slate-400">Stage</div>
          <div className="mt-1">
            <span className={`inline-block rounded-md border px-1.5 py-0.5 text-[11px] font-semibold ${stage.badgeClass}`}>
              {stage.label}
            </span>
          </div>
        </div>
      </div>

      {/* Retention control */}
      <div className="mt-4 flex flex-wrap items-center justify-between gap-2 rounded-2xl border border-slate-200/80 bg-slate-50/70 px-3.5 py-2.5 dark:border-slate-800 dark:bg-slate-900/40">
        <span className="text-xs font-medium text-slate-700 dark:text-slate-300">
          Target Retention Setting: <strong className="tabular-nums">{Math.round(retention * 100)}%</strong>
        </span>
        <div className="flex gap-1.5" role="group" aria-label="Target Retention percentage">
          {[0.85, 0.9, 0.95].map((r) => (
            <button
              key={r}
              type="button"
              onClick={() => setRetention(r)}
              className={`min-h-8 rounded-lg px-2.5 text-xs font-semibold tabular-nums transition-colors ${
                retention === r
                  ? 'bg-indigo-600 text-white dark:bg-indigo-500'
                  : 'border border-slate-200 bg-white text-slate-700 hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-300'
              }`}
            >
              {Math.round(r * 100)}%
            </button>
          ))}
        </div>
      </div>

      {/* Four ratings matching ConfidenceRatingSheet */}
      <div className="mt-5">
        <p className="mb-2.5 text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">
          Click a Recall Grade to Simulate Next Review
        </p>
        <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-4">
          {RATINGS.map((r) => (
            <button
              key={r.code}
              type="button"
              onClick={() => setSim((prev) => stepFsrs(prev, r.code, retention))}
              className={`flex min-h-16 flex-col items-start justify-between rounded-2xl border bg-white p-3 text-left transition-all active:scale-[0.98] dark:bg-slate-900/80 ${r.ringClass}`}
            >
              <div className="flex w-full items-center justify-between gap-1">
                <span className={`text-sm font-bold ${r.textClass}`}>{r.label}</span>
                <span className="text-xs font-bold tabular-nums text-slate-700 dark:text-slate-200">
                  {previews[r.code] === 0 ? '< 1d' : `+${previews[r.code]}d`}
                </span>
              </div>
              <span className="mt-1 text-[11px] leading-snug text-slate-500 dark:text-slate-400">
                {r.hint}
              </span>
            </button>
          ))}
        </div>
      </div>

      {sim.history.length > 0 && (
        <div className="mt-4 flex flex-wrap items-center gap-2 text-xs text-slate-500 dark:text-slate-400">
          <span className="font-semibold text-slate-700 dark:text-slate-300">Recent steps:</span>
          {sim.history.map((h) => (
            <span
              key={h.step}
              className="rounded-lg border border-slate-200 bg-slate-50 px-2 py-0.5 tabular-nums dark:border-slate-800 dark:bg-slate-900"
            >
              #{h.step} {h.grade} → +{h.scheduledDays}d
            </span>
          ))}
        </div>
      )}
    </div>
  );
};
