# User Workflows: Review – Spaced Repetition

**Document Version:** 1.0.0  
**Verification Target:** `fred.tasks`  
**Purpose:** Comprehensive, step-by-step user interaction sequences and business logic flows.

---

## Workflow 1: First Launch & Onboarding Journey

1. **User Action:** User installs and launches the application for the first time.
2. **System State:** App checks local preferences (`has_completed_onboarding == false`).
3. **Screen Displayed:** `/onboarding` carousel opens.
   - Slide 1: Welcome message emphasizing spaced repetition for notes/books.
   - Slide 2: Educational explanation of the Ebbinghaus Forgetting Curve.
   - Slide 3: How the FSRS algorithm schedules reviews at optimum retrievability.
   - Slide 4: "Ready to start?" with inspiration presets (Anatomy, Company Law, etc.).
4. **User Action:** User taps "Get Started".
5. **System Response:**
   - Sets `has_completed_onboarding = true` in local preferences.
   - Navigates to `/` (Tasks main tab).
   - Shows clean empty state: "No tasks yet", "Create your first task using the Add Task button."

---

## Workflow 2: Topic Creation Workflow

1. **User Action:** User taps the Floating Action Button (`+`) on either the Tasks or To-Do tab.
2. **Screen Displayed:** Add Topic modal bottom sheet slides up.
3. **User Inputs:**
   - **Task Name:** Types e.g. "Action Potentials & Synapses".
   - **Project:** Either taps an existing project from the auto-complete suggestions or types a new project name (e.g. "Neurobiology").
   - **Notes (Optional):** Types study notes, page numbers, or lecture references (e.g. "Guyton & Hall Chapter 45, review diagrams on p. 572").
4. **User Action:** Taps "Save" / "Add Task".
5. **System Logic & Persistence:**
   - Generates unique UUID `id`.
   - Populates database record in table `tasks`:
     - `id`: `<uuid>`
     - `name`: `"Action Potentials & Synapses"`
     - `project`: `"Neurobiology"`
     - `notes`: `"Guyton & Hall Chapter 45..."`
     - `stability`: `0.0`
     - `difficulty`: `0.0`
     - `elapsed_days`: `0`
     - `scheduled_days`: `0`
     - `state`: `0` (Unseen)
     - `review_count`: `0`
     - `last_review`: `null`
     - `next_practice_date`: `now()` (due immediately)
     - `created_at`: `now()`
     - `updated_at`: `now()`
   - Emits change event to reactive query streams.
   - Closes bottom sheet.
   - Newly created topic appears immediately in Tasks tab and in To-Do queue.

---

## Workflow 3: Study Session & Confidence Rating Journey

1. **User Context:** Student opens the **To-Do** tab (`/to-do`) where topics due today or overdue are listed.
2. **User Action:** Student picks a topic (e.g. "Action Potentials & Synapses").
   - Student reviews their own textbook, physical notes, or lecture recording.
3. **User Action:** Once finished studying, student taps the checkbox or "Mark task done" button.
4. **Screen Displayed:** The **Confidence Rating Sheet** appears over the screen.
   - Shows the 4 rating options with their real-time calculated next due dates:
     - **Relearn (Again):** Interval: "1 day"
     - **Hard:** Interval: "1 day"
     - **Good:** Interval: "3 days"
     - **Easy:** Interval: "16 days"
5. **User Action:** Student taps one rating button (e.g. **Good**).
6. **System Business Logic Execution:**
   - Retrieves user's `request_retention` ($r = 0.90$) and `maximum_interval` ($M = 36500$).
   - Passes topic's current state to FSRS scheduler:
     - Rating = `Good` ($G = 3$).
     - First review from `Unseen` state:
       $$S_0 = w_2 = 3.2602$$
       $$D_0 = \text{clamp}(w_4 - \exp(w_5 \cdot (3 - 1)) + 1, 1.0, 10.0) = \text{clamp}(7.0114 - \exp(0.57 \cdot 2) + 1, 1, 10) \approx 4.88$$
       $$\text{interval} = \text{round}(S_0) = 3 \text{ days}$$
       $$\text{next\_practice\_date} = \text{today} + 3 \text{ days}$$
       $$\text{state} = 2 \text{ (Review)}$$
       $$\text{review\_count} = 1$$
       $$\text{last\_review} = \text{now}()$$
   - Executes SQL update on `tasks`.
   - If enabled, logs review event in `review_logs`.
7. **UI Feedback:**
   - Checkbox animates with green ripple.
   - Topic disappears from To-Do queue.
   - If no more topics are due today: transitions to celebratory "Done for today" view (`all_done.svg`).

---

## Workflow 4: Subsequent Review & Relearning Journey

1. **Context:** 3 days later, "Action Potentials & Synapses" appears in the To-Do queue because `next_practice_date <= today`.
2. **Scenario A (Successful Recall):**
   - Student marks done and rates **Good** ($G = 3$).
   - Elapsed days $t = 3$. Retrievability $R = (1 + \text{FACTOR} \cdot 3 / 3.26)^{-0.2} \approx 0.90$.
   - FSRS stability update:
     $$S_{new} = S \cdot (1 + \exp(w_8) \cdot (11 - D) \cdot S^{-w_9} \cdot (\exp((1 - R) \cdot w_{10}) - 1) \cdot h \cdot e) \approx 8.4 \text{ days}$$
   - Scheduled days becomes 8 days.
   - Mastery status transitions from `Learning` to `Developing` ($6 < \text{scheduledDays} \le 21$).
3. **Scenario B (Forgetting / Relearn):**
   - Student was completely lost and selects **Relearn** ($G = 1$).
   - FSRS lapse update:
     $$S'_{recall} = w_{11} \cdot D^{-w_{12}} \cdot ((S + 1)^{w_{13}} - 1) \cdot \exp((1 - R) \cdot w_{14})$$
     $$S_{new} = \max(\min(S'_{recall}, S / \exp(w_{17} \cdot w_{18})), 0.001) \approx 0.85 \text{ days}$$
   - Scheduled interval resets to **1 day**.
   - Topic remains in `Learning` state and will be reviewed again tomorrow.

---

## Workflow 5: Calendar Planning & Workload Inspection

1. **User Action:** Student taps the Calendar icon in the app bar.
2. **Screen Displayed:** `/calendar` view.
3. **System Behavior:**
   - Executes aggregation query:
     ```sql
     SELECT strftime('%Y-%m-%d', next_practice_date) as due_date, COUNT(*) as count 
     FROM tasks GROUP BY due_date ORDER BY due_date ASC
     ```
   - Renders dot badges or count badges on upcoming dates (e.g., Nov 9: 4 reviews, Nov 12: 8 reviews).
4. **User Action:** Student taps a specific future date (e.g. 5 days from now).
5. **System Display:** Beneath the calendar grid, lists the exact topics scheduled for that day, showing their project names and mastery pills.

---

## Workflow 6: Project Organization & Batch Move

1. **User Action:** Student has several tasks created under "No Project" and wishes to organize them into a new course: "Biochemistry".
2. **User Action:** In the Tasks tab, student long-presses a topic to enter Multi-Select Mode.
3. **User Action:** Taps 4 other related topics.
4. **User Action:** Taps the "Move to project" icon in the selection action bar.
5. **Screen Displayed:** Dialog with list of existing projects and an "Add New Project" input.
6. **User Action:** Types "Biochemistry" and confirms.
7. **System Persistence:**
   - Executes SQL:
     ```sql
     UPDATE tasks SET project = 'Biochemistry', updated_at = datetime('now') 
     WHERE id IN ('uuid-1', 'uuid-2', 'uuid-3', 'uuid-4', 'uuid-5')
     ```
   - Multi-select mode exits.
   - All 5 topics now display the "Biochemistry" project tag.

---

## Workflow 7: Daily Morning Reminder Workflow

1. **Setup:** Student enables "Daily Reminders" in Settings (or after unlocking Premium) and sets the time to 09:00 AM.
2. **System Background Schedule:**
   - Android `WorkManager` (PeriodicWorkRequest) or `AlarmManager` schedules daily check at 09:00 AM.
3. **Trigger (09:00 AM):**
   - Background worker executes lightweight query:
     ```sql
     SELECT COUNT(*) FROM tasks WHERE date(next_practice_date) <= date('now')
     ```
   - If count $> 0$:
     - Posts system notification:
       - **Title:** `"Time for your daily review"`
       - **Body:** `"You have <count> topics due for review today. Keep your streak alive!"`
       - **Tap Action:** Launches app directly into the To-Do tab (`/to-do`).
   - If count $== 0$: No notification is sent, avoiding unnecessary distraction.

---

## Workflow 8: FSRS Algorithm Customization Journey

1. **User Action:** Student navigates to Settings -> taps "Algorithm Settings".
2. **Screen Displayed:** `/fsrs-settings`.
3. **User Action:**
   - Student changes **Target Retention** from `90%` to `85%` (allowing longer study intervals for lower pressure).
   - Student enters `365` into **Maximum Interval** to ensure at least annual refresher.
4. **System Logic & Persistence:**
   - Updates local table `user_settings`:
     ```sql
     UPDATE user_settings 
     SET request_retention = 0.85, maximum_interval = 365, updated_at = datetime('now')
     WHERE id = (SELECT id FROM user_settings LIMIT 1)
     ```
   - Future review rating calculations immediately use $r = 0.85$ and $M = 365$.
   - Existing scheduled intervals remain intact until their next individual review.
