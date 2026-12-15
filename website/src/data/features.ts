export interface FeatureItem {
  title: string;
  description: string;
}

export interface FeatureGroup {
  id: string;
  eyebrow: string;
  title: string;
  summary: string;
  accentHex: string;
  items: FeatureItem[];
}

export interface ThemePresetSpec {
  id: string;
  name: string;
  tagline: string;
  light: { bg: string; surface: string; primary: string; secondary: string; text: string; border: string };
  dark: { bg: string; surface: string; primary: string; secondary: string; text: string; border: string };
}

/**
 * Strictly grounded in verified implemented features documented in FEATURE_INVENTORY.md,
 * ConfidenceRatingSheet.kt, AnalyticsCalculator.kt, AppearanceSettingsScreen.kt,
 * NotificationSettingsScreen.kt, and LegalScreens.kt.
 */
export const FEATURE_GROUPS: FeatureGroup[] = [
  {
    id: 'scheduling',
    eyebrow: 'FSRS-6 Engine',
    title: 'Memory-Aware Spaced Repetition',
    summary:
      'Calculates tailored review intervals per topic using memory stability, difficulty, and recall feedback rather than rigid fixed spacing.',
    accentHex: '#4F46E5',
    items: [
      {
        title: '21-Parameter FSRS-6 Scheduling',
        description:
          'Tracks memory stability, topic difficulty, state progression (New, Learning, Review, Relearning), and optimal next review dates.',
      },
      {
        title: 'Four Feedback Grades with Live Previews',
        description:
          'Rate recall honestly using Relearn, Hard, Good, or Easy—seeing the exact predicted day interval for each choice before confirming.',
      },
      {
        title: 'Retrospective "Date last revised"',
        description:
          'Already studied a chapter yesterday or last month? Anchor topics to a historical date (or mark Not revised yet) without creating fake review logs.',
      },
      {
        title: 'Retention & Interval Guardrails',
        description:
          'Fine-tune Target Retention between 80% and 95% and configure your Maximum Interval ceiling (up to 36,500 days), or reschedule/reset topics anytime.',
      },
    ],
  },
  {
    id: 'organization',
    eyebrow: 'Study Management',
    title: 'Effortless Organisation & Navigation',
    summary:
      'Keep notes, subjects, and daily priorities tidy across compact phones, tablets, landscape views, and foldables.',
    accentHex: '#0EA5E9',
    items: [
      {
        title: 'Projects & Mastery Filtering',
        description:
          'Group topics into projects, attach optional study notes, search instantly, sort by due date or difficulty, and filter by Unseen, Learning, Developing, or Mastered.',
      },
      {
        title: 'Batch Multi-Select Controls',
        description:
          'Long-press to select multiple topics for fast batch project reassignment or cleanup, plus rename or delete entire project groups cleanly.',
      },
      {
        title: 'Swipe Pager, Widgets & Calendar',
        description:
          'Glide across Home, Topics, Analytics, and Settings via HorizontalPager, jump into the monthly Calendar, or pin the Due Reviews Home Screen Widget.',
      },
      {
        title: '32 Languages & Adaptive Multi-Device',
        description:
          'Study in 22 Indian Scheduled + 10 International languages (with RTL support), plus adaptive NavigationRail, two-pane tablets, and foldable hinge awareness.',
      },
    ],
  },
  {
    id: 'analytics',
    eyebrow: 'Clear Signals',
    title: 'Analytics, Heatmaps & History',
    summary:
      'Honest metrics separated into Recorded performance and Projected workload so you see actual consistency rather than vanity numbers.',
    accentHex: '#10B981',
    items: [
      {
        title: '52-Week Study Activity Heatmap',
        description:
          'Built strictly from logged review sessions with an authoritative "Last active" badge, 5 theme-derived intensity levels, and tap-to-inspect days.',
      },
      {
        title: '14-Day Trend & Grade Distribution',
        description:
          'Examine daily review volume alongside recall rate, Relearn/Hard/Good/Easy proportions, and project-by-project mastery comparison.',
      },
      {
        title: '7-Day & 30-Day Workload Forecast',
        description:
          'Preview upcoming daily revision spikes ahead of exams using your topics’ actual scheduled review dates.',
      },
      {
        title: '19 Insights, Forgetting Curve & History',
        description:
          'Inspect Challenging Topics Radar, empirical Forgetting Curve, Interval Horizon, Time-of-Day Recall Accuracy, Overdue Debt aging, Session Depth, and full review logs.',
      },
    ],
  },
  {
    id: 'customization',
    eyebrow: 'Local & Yours',
    title: 'Personalization, Reminders & Privacy',
    summary:
      'Offline-first architecture with thoughtful visual customization, customizable local reminders, and full ownership of your study files.',
    accentHex: '#8B5CF6',
    items: [
      {
        title: '8 Theme Presets & Accessibility Controls',
        description:
          'Choose Productive, Minimal, Matrix, AMOLED, Ocean, Forest, Sunset, or Material You alongside Light/Dark modes, 8 accents, font scales, density, and reduced animations.',
      },
      {
        title: 'Independent Notification Channels',
        description:
          'Configure Daily Summary, General Reminders, and per-topic custom times with 6 built-in original audio tones, preview playback, and boot/timezone rescheduling.',
      },
      {
        title: '100% Offline Room SQLite Storage',
        description:
          'Your notes, schedules, and review logs reside inside private on-device storage with zero developer accounts, zero trackers, and cleartext HTTP disabled.',
      },
      {
        title: 'Portable JSON Backup & Atomic Restore',
        description:
          'Export structured .json backups via Android’s document picker and restore safely inside atomic validated database transactions.',
      },
    ],
  },
];

/** Exact hex palettes matching app ThemeTokens.kt */
export const THEME_PRESETS: ThemePresetSpec[] = [
  {
    id: 'productive',
    name: 'Productive',
    tagline: 'Calm indigo & sky tones for deep study',
    light: { bg: '#F8FAFC', surface: '#FFFFFF', primary: '#4F46E5', secondary: '#0EA5E9', text: '#0F172A', border: '#E2E8F0' },
    dark: { bg: '#090D16', surface: '#111827', primary: '#6366F1', secondary: '#38BDF8', text: '#F8FAFC', border: '#334155' },
  },
  {
    id: 'minimal',
    name: 'Minimal',
    tagline: 'Clean neutral monochrome surfaces',
    light: { bg: '#F7F7F8', surface: '#FFFFFF', primary: '#18181B', secondary: '#52525B', text: '#09090B', border: '#E4E4E7' },
    dark: { bg: '#09090B', surface: '#141417', primary: '#E4E4E7', secondary: '#A1A1AA', text: '#FAFAFA', border: '#2E2E35' },
  },
  {
    id: 'matrix',
    name: 'Matrix',
    tagline: 'Dark surfaces with crisp digital-green accents',
    light: { bg: '#F2FBF5', surface: '#FFFFFF', primary: '#047857', secondary: '#059669', text: '#052E16', border: '#B7E4C7' },
    dark: { bg: '#050806', surface: '#0B120E', primary: '#00E676', secondary: '#10B981', text: '#E6FAED', border: '#1E3F2C' },
  },
  {
    id: 'amoled',
    name: 'AMOLED',
    tagline: 'True-black surfaces for OLED displays',
    light: { bg: '#FFFFFF', surface: '#F8FAFC', primary: '#2563EB', secondary: '#0284C7', text: '#020617', border: '#E2E8F0' },
    dark: { bg: '#000000', surface: '#08080A', primary: '#60A5FA', secondary: '#38BDF8', text: '#FAFAFA', border: '#26262E' },
  },
  {
    id: 'ocean',
    name: 'Ocean',
    tagline: 'Deep coastal blue and turquoise',
    light: { bg: '#F0F9FF', surface: '#FFFFFF', primary: '#0284C7', secondary: '#0D9488', text: '#082F49', border: '#BAE6FD' },
    dark: { bg: '#06131F', surface: '#0C1E2E', primary: '#38BDF8', secondary: '#2DD4BF', text: '#E0F2FE', border: '#1E4263' },
  },
  {
    id: 'forest',
    name: 'Forest',
    tagline: 'Muted natural greens & calm sage surfaces',
    light: { bg: '#F3F8F5', surface: '#FFFFFF', primary: '#15803D', secondary: '#0D9488', text: '#0E2918', border: '#C8E0D1' },
    dark: { bg: '#09130E', surface: '#102017', primary: '#34D399', secondary: '#5EEAD4', text: '#ECFDF5', border: '#274A36' },
  },
  {
    id: 'sunset',
    name: 'Sunset',
    tagline: 'Warm amber, sunset orange & muted rose',
    light: { bg: '#FFFAF5', surface: '#FFFFFF', primary: '#D97706', secondary: '#E11D48', text: '#291509', border: '#FDE68A' },
    dark: { bg: '#140B07', surface: '#21120C', primary: '#F59E0B', secondary: '#FB7185', text: '#FFFBEB', border: '#4D2E20' },
  },
  {
    id: 'material-you',
    name: 'Material You',
    tagline: 'Adapts to Android 12+ system wallpaper',
    light: { bg: '#F8FAFC', surface: '#FFFFFF', primary: '#4F46E5', secondary: '#0EA5E9', text: '#0F172A', border: '#E2E8F0' },
    dark: { bg: '#090D16', surface: '#111827', primary: '#6366F1', secondary: '#38BDF8', text: '#F8FAFC', border: '#334155' },
  },
];
