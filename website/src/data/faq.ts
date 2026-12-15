export interface FaqItem {
  id: string;
  question: string;
  answer: string;
}

export const FAQ_ITEMS: FaqItem[] = [
  {
    id: 'what-is-spacedrep',
    question: 'What is SpacedRep?',
    answer:
      'SpacedRep is an independent, offline-first Android spaced repetition and study-management application built with Jetpack Compose and Room SQLite. It helps learners organise subjects and topics into projects, schedule revisions with the FSRS-6 model, and inspect honest study progress over time.',
  },
  {
    id: 'what-is-spaced-repetition',
    question: 'What is spaced repetition?',
    answer:
      'Spaced repetition is a study approach in which you review a concept shortly before you would naturally forget it, rather than cramming repeatedly on consecutive days. Each successful recall pushes the next scheduled revision further out, helping you spend effort mostly on harder or older material.',
  },
  {
    id: 'what-is-fsrs',
    question: 'What is FSRS?',
    answer:
      'FSRS (Free Spaced Repetition Scheduler) is an open memory-scheduling model. SpacedRep uses FSRS-6’s 21-parameter state machine—tracking memory Stability (how long an interval stays durable), Difficulty, and Retrievability—to adjust intervals dynamically based on your recall rating.',
  },
  {
    id: 'is-it-free',
    question: 'Is SpacedRep completely free?',
    answer:
      'Yes. SpacedRep contains no advertisements, no paid subscriptions, no locked pro themes or analytics, and no feature restrictions. All 32 languages, 19 analytics views, widgets, and backup tools are free for every learner.',
  },
  {
    id: 'languages-widgets',
    question: 'Which languages and launcher widgets are supported?',
    answer:
      'SpacedRep v1.2.0 supports 32 languages—all 22 Indian Scheduled Languages plus 10 International languages (including RTL mirroring for Arabic, Urdu, Kashmiri, and Sindhi)—and includes a resizable Home Screen Due Reviews Widget with per-project breakdowns.',
  },
  {
    id: 'internet-required',
    question: 'Does SpacedRep require an internet connection?',
    answer:
      'No. SpacedRep runs offline on your Android device. Topics, notes, review history, appearance presets, and notification preferences are stored locally in Android’s private Room SQLite database and Jetpack DataStore—no sign-up or developer cloud server is needed.',
  },
  {
    id: 'how-schedules-calculated',
    question: 'How are review schedules calculated?',
    answer:
      'When you review a due topic, you rate how easily you remembered it using four grades: Relearn, Hard, Good, or Easy. FSRS-6 updates the topic’s stability and difficulty and calculates the next due date scaled by your Target Retention setting (default 90%, adjustable from 80%–95%) and Maximum Interval limit.',
  },
  {
    id: 'organise-projects',
    question: 'Can I organise topics into projects and log past study dates?',
    answer:
      'Yes. Every topic can be grouped under a project label with optional notes, searched, batch-moved, or filtered by mastery stage (Unseen, Learning, Developing, Mastered). When adding a topic you have already studied earlier, you can set "Date last revised" (Today, Yesterday, 1 Week Ago, or a custom past date) so the initial FSRS schedule anchors from that date without creating synthetic review logs.',
  },
  {
    id: 'backup-restore',
    question: 'Can I back up and restore my data?',
    answer:
      'Yes. Under Settings, you can export your entire study catalog, review logs, and per-topic reminder configurations to a portable .json file via Android’s system document picker (Storage Access Framework), or restore an exported v1/v2 JSON backup inside an atomic validated transaction. Exported JSON files are plain readable text, so keep them in trusted storage.',
  },
];
