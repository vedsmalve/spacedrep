export interface LegalSectionItem {
  heading: string;
  body: string;
}

export const PRIVACY_POLICY_DRAFT: LegalSectionItem[] = [
  {
    heading: '1. Overview & Developer Identity',
    body: 'SpacedRep is an independent, free, and non-monetized Android spaced-repetition and study-management application developed by Ved (contact: vedsmalve@yahoo.com). There are no advertisements, subscriptions, in-app purchases, or third-party behavioral tracking SDKs in SpacedRep.',
  },
  {
    heading: '2. Information Stored Locally on Your Device',
    body: 'All study content you create—including project names, topic titles, notes, historical revision dates, FSRS scheduling parameters (stability, difficulty, intervals), review logs, appearance customizations, and notification preferences—is stored locally on your device inside app-private SQLite (spacedrep.db), Jetpack DataStore files, and app-private SharedPreferences.',
  },
  {
    heading: '3. Data Collection, Servers & Third-Party Sharing',
    body: 'SpacedRep does not operate proprietary remote servers, user accounts, or cloud analytics endpoints. We do not collect, transmit, sell, or share your personal data or study topics with advertisers, data brokers, or third parties. Android OS-level services (such as Android Auto Backup if enabled in your device settings) operate under Google/device manufacturer policies rather than SpacedRep servers.',
  },
  {
    heading: '4. Device Permissions Explained',
    body: 'Notifications (POST_NOTIFICATIONS on Android 13+) are requested only if you opt into study reminders and are used strictly on-device to render scheduled alerts. Boot & Timezone broadcasts (RECEIVE_BOOT_COMPLETED) are used locally by WorkManager to reschedule active reminders after device restarts, updates, or timezone changes.',
  },
  {
    heading: '5. Backups, Exports & Security Controls',
    body: 'App-private storage relies on Android application sandboxing and device encryption where supported. Android Auto Backup rules restrict system backups strictly to spacedrep.db, spacedrep_prefs.xml, and DataStore preferences while excluding temporary/cache paths. When you choose Export (.json) via Android’s document picker, the file saved to your chosen folder is plain readable JSON text, so you remain responsible for keeping exported backups secure.',
  },
  {
    heading: '6. Data Retention, Deletion & User Control',
    body: 'Your study data stays on your device for as long as SpacedRep remains installed or until you remove it. You can delete individual topics or projects at any time, erase all local topics, logs, and settings via Settings -> Delete All Local Study Data, or uninstall SpacedRep to clear app-private storage.',
  },
  {
    heading: '7. Audience & Contact',
    body: 'SpacedRep is a general educational productivity tool for students and lifelong learners. Because SpacedRep does not support accounts or collect data onto developer servers, no personal information from children is collected by the developer. For privacy inquiries, email vedsmalve@yahoo.com.',
  },
];

export const TERMS_OF_USE_DRAFT: LegalSectionItem[] = [
  {
    heading: '1. Acceptance & Free Educational Access',
    body: 'By installing or using SpacedRep, you agree to use the application for lawful personal, academic, or educational study purposes. SpacedRep is offered free of charge without advertisements, subscriptions, or paid feature restrictions.',
  },
  {
    heading: '2. Ownership of Your Study Content & Backups',
    body: 'You retain full ownership and responsibility for all topics, project labels, notes, and JSON backup exports you create or import into SpacedRep. Because the application operates offline without developer-hosted cloud storage, you are responsible for maintaining periodic backups of important study material.',
  },
  {
    heading: '3. Educational-Purpose Disclaimer',
    body: 'SpacedRep provides FSRS-6 spaced-repetition scheduling as an organisational study aid. It does not guarantee exam scores, grades, certifications, or memory outcomes; always adapt your study schedule to your actual academic goals.',
  },
  {
    heading: '4. Intellectual Property & Open-Source Notice',
    body: 'The SpacedRep name, original UI source code, vector graphics, bundled audio files, and theme designs are created by Ved. Underlying open-source software libraries (Kotlin, AndroidX, Jetpack Compose, Room, WorkManager, DataStore, WindowManager) and the FSRS-6 mathematical specification remain governed by their respective open-source licenses.',
  },
  {
    heading: '5. Availability & No Warranty',
    body: 'SpacedRep is provided on an "as is" and "as available" basis without express or implied warranties, including uninterrupted background reminder delivery across varied Android manufacturer battery-saving behaviors, to the fullest extent permitted by applicable law.',
  },
  {
    heading: '6. Limitation of Liability',
    body: 'To the fullest extent permitted by law, the developer shall not be liable for indirect, incidental, or consequential damages, or for data loss resulting from device failure, app uninstallation prior to exporting a backup, or corrupted external JSON files.',
  },
  {
    heading: '7. Updates, Governing Review Note & Contact',
    body: 'Draft Note: Jurisdiction/governing-law terms remain open for formal legal review before public storefront publication or domain hosting. Questions regarding these draft terms may be sent to vedsmalve@yahoo.com.',
  },
];
