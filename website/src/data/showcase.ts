export type ShowcaseDeviceForm = 'phone' | 'tablet' | 'foldable';

export interface ShowcaseVariant {
  id: string;
  label: string;
  formFactor: ShowcaseDeviceForm;
  imageSrc: string;
  imageAlt: string;
  aspectClass: string;
  captureNote: string;
}

export interface ShowcaseTab {
  id: string;
  shortTitle: string;
  title: string;
  subtitle: string;
  highlights: string[];
  variants: ShowcaseVariant[];
}

export const SHOWCASE_TABS: ShowcaseTab[] = [
  {
    id: 'home',
    shortTitle: 'Home Queue',
    title: 'Home Study Dashboard & Daily Queue',
    subtitle:
      'Open directly to overdue and due-today revisions with your streak badge, one-tap review session launch, 7-day workload strip, and top-bar Calendar shortcut.',
    highlights: [
      'Live overdue and today topic grouping with instant review triggers',
      '7-day upcoming workload strip showing due topic density at a glance',
      'Smooth HorizontalPager swipe navigation across Home, Topics, Analytics, and Settings',
    ],
    variants: [
      {
        id: 'home-phone-dark',
        label: 'Phone (Dark)',
        formFactor: 'phone',
        imageSrc: '/images/screenshots/home-portrait.webp',
        imageAlt:
          'Actual screenshot of SpacedRep Android Home screen on phone in dark mode showing 1 Review Due hero card, 7-Day Scheduled Workload bar, Overdue topic card, Projects Overview, and 4-tab navigation bar',
        aspectClass: 'aspect-[9/20]',
        captureNote: 'Real device capture · OnePlus Nord CE (Portrait Dark)',
      },
      {
        id: 'home-tablet-dark',
        label: 'Expanded Tablet',
        formFactor: 'tablet',
        imageSrc: '/images/screenshots/home-tablet-dark.webp',
        imageAlt:
          'Actual screenshot of SpacedRep Home dashboard on an expanded tablet display with NavigationRail on the left, Hero Card and Projects Overview in the first column, and Overdue and Due Today cards side-by-side',
        aspectClass: 'aspect-[4/3]',
        captureNote: 'Real Jetpack Compose adaptive capture · Expanded Dark (980x740dp)',
      },
      {
        id: 'home-light',
        label: 'Landscape (Light)',
        formFactor: 'tablet',
        imageSrc: '/images/screenshots/home-light.webp',
        imageAlt:
          'Actual screenshot of SpacedRep Home screen on Android in light mode landscape orientation with start-edge NavigationRail and two-pane layout clear of the punch-hole cutout',
        aspectClass: 'aspect-[20/9]',
        captureNote: 'Real device capture · OnePlus Nord CE (Landscape Light)',
      },
    ],
  },
  {
    id: 'topics',
    shortTitle: 'Topics & Scheduling',
    title: 'Topics Catalog, Projects & Retrospective Dating',
    subtitle:
      'Organise subjects into projects, inspect progress by mastery stage, search or batch-manage items, and anchor new topics to any past revision date.',
    highlights: [
      'Filter pills for All, Unseen, Learning, Developing, and Mastered stages',
      'Search, sort by due date or difficulty, and batch move or delete across projects',
      '"Date last revised" picker anchors past studies (Today, Yesterday, 1 Week Ago, or Not revised yet) without fake review logs',
    ],
    variants: [
      {
        id: 'topics-list',
        label: 'Catalog & Filters',
        formFactor: 'phone',
        imageSrc: '/images/screenshots/topics-portrait.webp',
        imageAlt:
          'Actual screenshot of SpacedRep Topics tab showing project mastery summary bar, All and Unseen filter chips, search and sort toolbar icons, topic cards, and add button',
        aspectClass: 'aspect-[9/20]',
        captureNote: 'Real device capture · Topics Catalog with Gestural Navigation',
      },
      {
        id: 'topics-add-ime',
        label: 'Topic Editor + Date Picker',
        formFactor: 'phone',
        imageSrc: '/images/screenshots/add-topic-sheet.webp',
        imageAlt:
          'Actual screenshot of SpacedRep Add Topic bottom sheet with keyboard open showing Topic Name, Project, Notes, and Date Last Revised fields scrolled cleanly above Android software keyboard',
        aspectClass: 'aspect-[9/20]',
        captureNote: 'Real device capture · AddEditTopicSheet with Live Software IME',
      },
    ],
  },
  {
    id: 'calendar',
    shortTitle: 'Calendar',
    title: 'Monthly Due-Date Calendar & Daily Breakdown',
    subtitle:
      'Step directly from Home into an interactive monthly calendar highlighting scheduled load indicators, then inspect any day’s queue.',
    highlights: [
      'Proportional flex calendar cells built to scale cleanly from 320dp phones to tablets',
      'Per-day visual indicators marking days with scheduled revisions',
      'Two-pane desktop/tablet mode pairs the month grid next to selected-day topics',
    ],
    variants: [
      {
        id: 'calendar-light',
        label: 'Phone (Light)',
        formFactor: 'phone',
        imageSrc: '/images/screenshots/calendar-portrait-light.webp',
        imageAlt:
          'Actual screenshot of SpacedRep monthly Review Calendar in light mode displaying November 2026 grid, scheduled indicator dot, selected day highlight, and day schedule below',
        aspectClass: 'aspect-[9/20]',
        captureNote: 'Real device capture · OnePlus Nord CE (Portrait Light)',
      },
      {
        id: 'calendar-twopane',
        label: 'Two-Pane Tablet',
        formFactor: 'tablet',
        imageSrc: '/images/screenshots/calendar-twopane.webp',
        imageAlt:
          'Actual screenshot of SpacedRep Calendar on expanded dark screen showing month grid on the left pane and Scheduled for Today topic card on the right pane',
        aspectClass: 'aspect-[4/3]',
        captureNote: 'Real Jetpack Compose adaptive capture · Two-Pane Dark',
      },
    ],
  },
  {
    id: 'analytics',
    shortTitle: 'Analytics & Heatmap',
    title: '52-Week Activity Heatmap & FSRS Analytics',
    subtitle:
      'Every metric is computed strictly from logged review history—separating recorded performance clearly from projected upcoming revision queues.',
    highlights: [
      '7 timeframe filters (Today through All Time) plus per-project filtering',
      'GitHub-style 52-week Study Activity Heatmap with authoritative "Last active" badge',
      'Recall rating splits, Topic Mastery progression bars, streaks, 14-day trend, and 7D/30D forecast',
    ],
    variants: [
      {
        id: 'analytics-full',
        label: 'Analytics Dashboard',
        formFactor: 'tablet',
        imageSrc: '/images/screenshots/analytics-dashboard.webp',
        imageAlt:
          'Actual screenshot of SpacedRep Analytics dashboard showing Total Reviews, Current Streak, Mastery Level, Retention Rate, 52-week Study Activity Heatmap with Last active badge, Recall Confidence Ratings, Topic Mastery Stages, and Workload Forecast',
        aspectClass: 'aspect-[4/3]',
        captureNote: 'Real Jetpack Compose adaptive capture · Analytics Two-Pane Grid',
      },
    ],
  },
  {
    id: 'themes',
    shortTitle: 'Themes & Looks',
    title: '8 Built-In Theme Presets & Live Appearance Controls',
    subtitle:
      'Tailor colours, brightness, accents, typography scale, density, motion, and haptic feedback—all unlocked by default.',
    highlights: [
      '8 presets: Productive, Minimal, Matrix, AMOLED, Ocean, Forest, Sunset, Material You',
      'System, Light, and Dark modes plus 8 accessible primary accent overrides',
      'App-level font scale (Small to Extra Large), Comfortable/Compact density, and Reduced Animations',
    ],
    variants: [
      {
        id: 'appearance-two-pane',
        label: 'Appearance & Live Preview',
        formFactor: 'tablet',
        imageSrc: '/images/screenshots/appearance-themes.webp',
        imageAlt:
          'Actual screenshot of SpacedRep Appearance & Personalization showing Live Theme Preview card and Brightness selector on the left beside all 8 Theme Presets and Accent Colour Override swatches on the right',
        aspectClass: 'aspect-[4/3]',
        captureNote: 'Real Jetpack Compose adaptive capture · Sticky Live Preview',
      },
    ],
  },
  {
    id: 'adaptive',
    shortTitle: 'Foldables & Settings',
    title: 'Foldable Hinge Awareness, Backups & Privacy Control',
    subtitle:
      'Powered by Material 3 Adaptive and Jetpack WindowManager so cards avoid vertical and horizontal folds cleanly, paired with portable JSON backups.',
    highlights: [
      'Detects Foldable Book (vertical fold) and Tabletop (horizontal fold) postures cleanly',
      '3 notification categories with bundled WAV audio previews & boot/timezone rescheduling',
      'Portable .json export/import via Android Storage Access Framework plus one-tap local reset',
    ],
    variants: [
      {
        id: 'foldable-book-view',
        label: 'Foldable Book Split',
        formFactor: 'foldable',
        imageSrc: '/images/screenshots/foldable-book.webp',
        imageAlt:
          'Actual capture of SpacedRep Home dashboard in Foldable Book posture splitting NavigationRail, Hero card, Workload and Projects to the left of the central vertical hinge gap and due topics to the right',
        aspectClass: 'aspect-[10/11]',
        captureNote: 'Real Jetpack Compose WindowManager test · Foldable Book (760x840dp)',
      },
      {
        id: 'settings-two-pane-view',
        label: 'Settings & Legal Hub',
        formFactor: 'tablet',
        imageSrc: '/images/screenshots/settings-twopane.webp',
        imageAlt:
          'Actual screenshot of SpacedRep Settings in landscape two-pane layout displaying Personalization and Reminders on the left and Privacy Policy, Terms and Conditions, and Data & Privacy on the right',
        aspectClass: 'aspect-[20/9]',
        captureNote: 'Real device capture · OnePlus Nord CE (Landscape Settings)',
      },
    ],
  },
];
