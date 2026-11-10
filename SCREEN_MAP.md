# Screen Map & Navigation Hierarchy: Review – Spaced Repetition

**Document Version:** 1.0.0  
**Verification Target:** `fred.tasks`  
**Classification:** All routes verified against compiled application routing table (`A.po(...)` in `main.dart.js`) and UI component graphs.

---

## 1. Route Registry

| Route Path | Route Name | Screen / Purpose | Access / Trigger |
| :--- | :--- | :--- | :--- |
| `/` | `tasks` | **Main Workspace**: Topic listing with project & status filtering | Default start destination when onboarding is completed |
| `/to-do` | `todo` | **Study Queue**: Today's and overdue topics ready for active review | Bottom navigation tab 2 |
| `/calendar` | `calendar` | **Review Calendar**: Monthly overview of scheduled study workload | App bar icon or tab |
| `/onboarding` | `onboarding` | **Onboarding Carousel**: 4-step introduction to FSRS & forgetting curve | First launch / fresh install |
| `/settings` | `settings` | **Settings & Profile**: Theme, sync status, algorithm link, about | Bottom navigation tab 3 |
| `/fsrs-settings` | `fsrs_settings` | **Algorithm Configuration**: Target retention & max interval | Settings screen -> "Algorithm Settings" |
| `/premium-promo`| `premium_promo` | **Premium Paywall / Offer**: Backup & reminders upgrade | Settings -> "Get Premium" or gated feature click |
| `/sign-in` | `sign_in` | **Authentication Screen**: Google / Apple / Email login | Settings -> "Sign In" |
| `/welcome` | `web_welcome` | **Web Welcome Screen**: Platform switcher / landing page | Web client entrypoint |
| `/loading` | `loading` | **Splash / Sync Loading Screen**: Database migration & initial sync | Cold start / authentication callback |

---

## 2. Navigation Architecture Diagram

```mermaid
flowchart TD
    ColdStart["App Launch"] --> HasSeenOnboarding{"Seen Onboarding?"}
    HasSeenOnboarding -- "No" --> OnboardingScreen["/onboarding<br/>(4 Carousel Slides + Examples)"]
    OnboardingScreen --> MarkOnboardingDone["Tap 'Get Started'"] --> MainShell
    HasSeenOnboarding -- "Yes" --> MainShell["Main Application Shell"]

    subgraph MainShell["Main Shell (Bottom Navigation)"]
        TabTasks["Tab 1: Tasks Screen<br/>(/)<br/>• All Topics Catalog<br/>• Project Dropdown<br/>• Sort & Status Filter"]
        TabTodo["Tab 2: To-Do Screen<br/>(/to-do)<br/>• Today's Due Topics<br/>• Overdue Topics<br/>• Active Study List"]
        TabProfile["Tab 3: Profile & Settings<br/>(/settings)<br/>• Sync State<br/>• Theme Selector<br/>• App Details"]
    end

    TabTasks --> FABAddTopic["Tap Floating Action Button (+)"]
    TabTodo --> FABAddTopic
    FABAddTopic --> AddTopicSheet["Add Topic Modal Sheet<br/>• Name Input<br/>• Project Selector/Create<br/>• Optional Notes"]

    TabTodo --> TapStudyTopic["Tap Topic Checkbox<br/>'Mark task done'"]
    TabTasks --> TapStudyTopic
    TapStudyTopic --> ConfidenceRatingModal["Confidence Rating Sheet<br/>1: Relearn (Red)<br/>2: Hard (Orange)<br/>3: Good (Green)<br/>4: Easy (Blue)<br/>[Shows Next Interval Preview]"]
    ConfidenceRatingModal --> UpdateFSRS["Update FSRS State<br/>Recalculate Stability & Due Date<br/>Save to Local DB"]
    UpdateFSRS --> AllDoneCheck{"Any more due today?"}
    AllDoneCheck -- "No" --> AllDoneState["Show 'All Done for Today'<br/>(Celebration Graphic)"]

    TabTasks --> TapSortFilter["Tap Sort/Filter Icon"]
    TapSortFilter --> SortFilterModal["Sort & Filter Sheet<br/>• Sort: A-Z / Due Date / Created<br/>• Filter: Status (Unseen, Learning, etc.)<br/>• Clear Filters Action"]

    TabTasks --> TapCalendarIcon["Tap Calendar Icon"]
    TapCalendarIcon --> CalendarScreen["Calendar Screen<br/>(/calendar)<br/>• Day-by-day review counts<br/>• Day selection & task list"]

    TabProfile --> TapFSRSSettings["Tap 'Algorithm Settings'"]
    TapFSRSSettings --> FSRSSettingsScreen["/fsrs-settings<br/>• Target Retention Slider (80%-95%)<br/>• Maximum Interval (Days)<br/>• Explanatory Guides"]

    TabProfile --> TapGetPremium["Tap 'Get Premium'"]
    TabProfile --> TapSignIn["Tap 'Sign In'"]
    TapGetPremium --> PremiumPromoScreen["/premium-promo<br/>• Benefits List (Sync, Reminders)<br/>• Lifetime Purchase Button<br/>• Restore Purchases Action"]
    TapSignIn --> SignInScreen["/sign-in<br/>• Google Login<br/>• Apple ID Login<br/>• Email Magic Link"]
```

---

## 3. Detailed Screen Specifications

### Screen 1: Tasks / All Topics Catalog (`/`)
- **App Bar**:
  - Left / Center: Project selector dropdown (`"All Projects"` or selected project).
  - Right Actions:
    - Search icon (opens search bar).
    - Sort & Filter icon (opens filter modal).
    - Calendar navigation shortcut.
- **Body**:
  - Filter chips / header summary: active filter indicators with counts (`"<N> tasks"`).
  - Scrollable topic list items:
    - Title (`name`).
    - Project tag badge (colored tag or hidden if filtered to single project).
    - Status pill:
      - `Unseen` (gray)
      - `Learning` (amber)
      - `Developing` (blue)
      - `Mastered` (emerald green)
    - Due badge (`"Today"`, `"Tomorrow"`, `"In X days"`, `"X days overdue"`).
    - Quick-action completion checkbox.
- **Bottom**: Bottom navigation bar + Floating Action Button (`+`).

### Screen 2: To-Do / Active Study Queue (`/to-do`)
- **App Bar**: Title `"To-do"`, project filter dropdown.
- **Body**:
  - Section 1: **Overdue** (red/urgent highlight) with badge `"X days overdue"`.
  - Section 2: **Due Today** with badge `"Due today"`.
  - Empty state when queue is cleared: Celebratory illustration (`all_done.svg`), header `"Done for today"` (`gxa`), and subtext `"Review tasks to see your progress."`.
- **Interactions**:
  - Tapping a topic opens its detail sheet / notes.
  - Tapping the completion checkbox opens the Confidence Rating Sheet.

### Screen 3: Confidence Rating Sheet (Modal Bottom Sheet)
- **Header**: Topic title being reviewed.
- **Body**:
  - Prompt: "How well did you remember this topic?"
  - 4 interactive rating cards arranged vertically or in a 2x2 grid:
    1. **Relearn** (`#D32F2F`): "Felt completely lost and need to relearn the material" -> Next due preview below (e.g. "1 day").
    2. **Hard** (`#F57C00`): "Recalled the main ideas but struggled with specific details" -> Next due preview (e.g. "1-2 days").
    3. **Good** (`#388E3C`): "Generally confident, even if you made small mistakes" -> Next due preview (e.g. "3-5 days").
    4. **Easy** (`#1976D2`): "Excellent recall, you already know the topic perfectly" -> Next due preview (e.g. "10-16 days").
- **Footer**: Cancel button.

### Screen 4: Add / Edit Topic Modal Sheet
- **Header**: "Add Task" or "Edit Task".
- **Fields**:
  - Name text field (autofocused, single/multi-line, max length recommended 120 chars).
  - Project dropdown/combo-box (select existing project or type to create a new project).
  - Notes field (expandable markdown text area for reference notes, chapter numbers, key takeaways).
- **Actions**:
  - Save / Create button (enabled when name is non-empty).
  - If editing: "Delete Task" button with warning confirmation.

### Screen 5: Review Calendar (`/calendar`)
- **Header**: Month & Year navigation (`<` Month `>`).
- **Body**:
  - 7x5 or 7x6 month grid.
  - Days marked with dot indicators or numbers showing review counts.
  - Highlight for current day (`Today`).
  - Below calendar: list of topics scheduled for the selected day.
  - Empty message if no topics: "No tasks for this day" (`gxb`).

### Screen 6: Algorithm Settings (`/fsrs-settings`)
- **Header**: "Algorithm Settings" with back arrow.
- **Content**:
  - Overview card explaining FSRS with link to technical documentation.
  - **Target Retention**:
    - Value readout (e.g., "90%").
    - Continuous or stepped slider (80% to 95%).
    - Explanatory bullet points on trade-off between study workload and forgetting rate.
  - **Maximum Interval**:
    - Number input with unit badge ("days").
    - Explanatory guide regarding 100-year default vs. 365-day annual review cap.
- **Actions**: Automatically saves on change or has explicit "Save" button.

### Screen 7: Profile & General Settings (`/settings`)
- **Sections**:
  1. **Account & Cloud Sync**:
     - User ID / email display.
     - Sync status pill: `Synced`, `Connecting...`, `Not backed up`.
     - Sign In / Sign Out button.
  2. **Premium**:
     - Premium status badge: `Free Account` or `Premium Active`.
     - "Get Premium" banner (if free).
  3. **General**:
     - Theme selector: Radio/Segmented control (`System` / `Light` / `Dark`).
     - Daily Reminder toggle and time picker (e.g. 09:00 AM).
  4. **Algorithm**:
     - "Algorithm Settings" navigation tile.
  5. **About**:
     - Version string.
     - Privacy Policy and Terms of Service.
     - "Delete Account" button (destructive modal confirmation).

### Screen 8: Premium Promo Modal (`/premium-promo`)
- **Header**: "Get Premium", subtitle: "Unlock the full potential of Review".
- **Feature Highlights**:
  - Icon 1: Cloud Backup & Multi-device Sync.
  - Icon 2: Daily morning reminders & streak notifications.
  - Icon 3: Support independent development.
- **Pricing Card**:
  - "One time purchase • Lifetime access".
  - Price button (e.g. "Buy for $X.YY").
- **Footer**: "Already purchased? Restore purchases".
