# SpacedRep v1.2.0 Release Notes

**Release Date:** December 15, 2026  
**Application ID:** `com.spacedrep.app`  
**Version:** `1.2.0` (`versionCode = 3`)  
**Compatibility:** Android 8.0 – 15 (`minSdk = 26`, `targetSdk = 35`)  
**Database:** Room Schema v4 (`spacedrep.db` — preserves all v1.1.0 user topics, review logs, themes, and preferences)

---

## What's New in v1.2.0

### 1. Complete 32-Language Localization & Full RTL Support
- **22 Indian Scheduled Languages:** Assamese (`as`), Bengali (`bn`), Bodo (`brx`), Dogri (`doi`), Gujarati (`gu`), Hindi (`hi`), Kannada (`kn`), Kashmiri (`ks`), Konkani (`kok`), Maithili (`mai`), Malayalam (`ml`), Manipuri / Meitei (`mni`), Marathi (`mr`), Nepali (`ne`), Odia (`or`), Punjabi (`pa`), Sanskrit (`sa`), Santali (`sat`), Sindhi (`sd`), Tamil (`ta`), Telugu (`te`), and Urdu (`ur`).
- **10 International Languages:** English (`en`), Spanish (`es`), French (`fr`), German (`de`), Portuguese (`pt`), Japanese (`ja`), Korean (`ko`), Simplified Chinese (`zh-CN`), Arabic (`ar`), and Indonesian (`id` — using canonical BCP 47 `"id"`).
- **Searchable Language Picker:** First-launch language selector and `Settings -> Language` switcher showing every language's native script alongside its English name.
- **Full RTL Mirroring:** Automatic right-to-left layout direction mirroring (`LayoutDirection.Rtl`, `AutoMirrored` icons) for Arabic, Urdu, Kashmiri, and Sindhi.

### 2. Interactive 6-Step Spotlight Tour & Searchable Help Guide
- **6-Step Interactive Spotlight Tour (`1 / 6` – `6 / 6`):** Walks new learners across Home Dashboard, Creating a Project, Adding a Topic, Rating a Review, Deep Analytics, and Settings with translucent cutout overlays, `Next`, and `Skip Tour`.
- **v1.1.0 Upgrade Protection:** Existing v1.1.0 users upgrading to v1.2.0 are automatically detected before tour/language flags initialize and proceed straight to their Home dashboard without interruption.
- **Help & User Guide (`Settings -> Help & User Guide`):** Searchable accordion manual with 7 detailed articles covering FSRS-6 scheduling, project management, retrospective dating, analytics insights, Home Screen Widgets, JSON backups, and `Replay App Tour`.

### 3. Home Screen Widget (`Due Reviews`)
- **Responsive Launcher Widget:** Supports compact (`2×2`) and expanded (`4×2` / `4×3`) layouts with automatic Light and Dark surface adaptation.
- **Project-Level Breakdown:** Displays total due reviews and per-project due counts using local calendar boundaries.
- **Direct Navigation & Auto-Refresh:** Tap the header to open Home, or tap any project row to jump directly to that project's due topics. Automatically updates on review completion, topic CRUD, JSON restore, periodic WorkManager refresh, and midnight date rollover.

### 4. Expanded Memory Analytics (19 Total Cards & Insights)
Preserves all 12 existing analytics cards and adds 7 background-computed (`Dispatchers.Default`) insights:
1. **Challenging Topics Radar** (ranked by historical `Again` lapses, with one-tap `Review` and `Edit` actions).
2. **Interval Distribution & Memory Horizon** (`1–3d`, `4–7d`, `8–21d`, `22–59d`, `60+d` buckets with median and average interval).
3. **Empirical Forgetting Curve** (`Short 1–3d`, `Medium 4–14d`, `Long 15–29d`, `Mature 30+d`, explicitly marking `< 3` samples rather than fabricating accuracy).
4. **Time-of-Day Recall Performance** (Morning / Afternoon / Evening / Night recall accuracy & peak study window).
5. **Overdue Debt & Backlog Aging** (`1–3d`, `4–7d`, `8–14d`, `15+d` overdue distribution + suggested catch-up pace).
6. **Intake vs. Graduation Velocity (30d)** (newly added topics vs. topics graduating to ≥ 21-day memory).
7. **Study Session Depth** (clusters reviews into study sessions split after `> 30` minute breaks).

### 5. Unified Branding, Adaptive Icon & Voluntary Creator Support
- Unified launcher adaptive icon (`ic_launcher_foreground`, `ic_launcher_background`, `ic_launcher_monochrome`), density mipmap PNGs, Android 12+ splash icon, and shared Compose `SpacedRepLogoMark`.
- Added `.github/FUNDING.yml` and build-flag-controlled (`ENABLE_EXTERNAL_DONATIONS`) Buy Me a Coffee creator support option alongside voluntary `spacedrep@upi` support—with zero ads, zero paywalls, and all features free forever.

---

## Upgrade Notes
- **Existing Users (v1.1.0 -> v1.2.0):** Same `applicationId = "com.spacedrep.app"` and Room v4 database schema (`spacedrep.db`). All existing topics, notes, review history, appearance settings, and notification preferences are preserved automatically.
