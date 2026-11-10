# SpacedRep Product Introduction Website

A responsive, accessible static introduction website for **SpacedRep**—an independent, free, offline-first spaced repetition and study-management Android application powered by the FSRS-6 algorithm.

> Built exclusively inside `website/` as a standalone React + TypeScript + Vite project. The Android application, Gradle build, package name, database, and signing configuration remain completely untouched.

---

## Prerequisites

- **Node.js:** `v20+` or `v24+` (developed and verified with `v24.20.0`)
- **npm:** `v10+` (developed and verified with `11.19.0`)

---

## Project Structure

```text
website/
├── public/
│   ├── 404.html                      # Static fallback 404 page
│   ├── favicon/
│   │   ├── favicon.svg               # Vector mark matching Android adaptive icon
│   │   ├── favicon-32x32.png
│   │   └── apple-touch-icon.png
│   └── images/
│       ├── og-preview.png            # Open Graph social card
│       └── screenshots/              # Verified WebP captures from the SpacedRep Android app
├── src/
│   ├── assets/SpacedRepLogo.tsx
│   ├── components/
│   │   ├── DeviceFrame.tsx           # Phone, tablet, and foldable hardware preview frames
│   │   ├── Footer.tsx
│   │   ├── FsrsInteractiveDemo.tsx   # Interactive FSRS-6 workflow simulation
│   │   ├── LegalDocumentView.tsx     # Privacy Policy, Terms of Use & About views
│   │   ├── Navbar.tsx                # Sticky responsive nav with Light/Dark switcher & mobile menu
│   │   └── RevealOnScroll.tsx        # Reduced-motion-safe reveal transitions
│   ├── data/
│   │   ├── faq.ts
│   │   ├── features.ts
│   │   ├── legal.ts
│   │   └── showcase.ts
│   ├── sections/
│   │   ├── DeveloperSection.tsx
│   │   ├── FaqSection.tsx
│   │   ├── FeaturesSection.tsx
│   │   ├── HeroSection.tsx
│   │   ├── HowItWorksSection.tsx
│   │   ├── PhilosophySection.tsx
│   │   └── ProductShowcase.tsx
│   ├── styles/index.css
│   ├── App.tsx
│   └── main.tsx
├── index.html
├── package.json
├── tsconfig.json
└── vite.config.ts
```

---

## Running Locally

From the `website/` directory:

```powershell
# 1. Install dependencies
npm install

# 2. Start local Vite development server
npm run dev
```

Vite serves the site at `http://localhost:5173` (or next available port) with fast Hot Module Replacement.

---

## Type-Checking & Building for Production

```powershell
# Run strict TypeScript check (tsc --noEmit) + Vite production bundle
npm run build
```

- **Output directory:** `website/dist/`
- Preview the compiled production bundle locally with:

```powershell
npm run preview
```

---

## Implemented Sections & Interactions

1. **Responsive Sticky Navbar:** Brand logo matching the Android icon, smooth section navigation, mobile menu drawer (`Escape` + click dismissal), and persistent Light / Dark mode toggle (`localStorage` + `prefers-color-scheme`).
2. **Hero Section:** Editorial intro (`Remember more. Revise smarter. Learn for life.`), Android feature highlights, authentic phone Home capture, and smooth scroll CTAs (without fabricated download/store links).
3. **Interactive Product Showcase:** 6-tab screenshot explorer (`Home Queue`, `Topics & Scheduling`, `Calendar`, `Analytics & Heatmap`, `Themes & Looks`, `Foldables & Settings`) with real multi-form-factor view switching (Phone Portrait Dark, Expanded Tablet, Landscape Light, Foldable Book).
4. **Grouped Features & Theme Palette Explorer:** 4 structured feature groups paired with an interactive 8-preset palette switcher (`Productive`, `Minimal`, `Matrix`, `AMOLED`, `Ocean`, `Forest`, `Sunset`, `Material You`).
5. **How Spaced Repetition & FSRS-6 Work:** 5-step study timeline paired with a clearly labeled **Interactive FSRS-6 Illustration** allowing visitors to test `Relearn`, `Hard`, `Good`, and `Easy` ratings and `85% / 90% / 95%` Target Retention live in the browser.
6. **Free Philosophy Section:** Highlights SpacedRep's permanent zero-monetization commitment (no ads, no paid subscriptions, no premium gates, no donation requests, no payment prompts).
7. **Developer Section:** Displays exact attribution (`Developed by Ved`, `Made with Love in India`, `Dedicated to all lifelong learners.`) and working `mailto:vedsmalve@yahoo.com` contact link.
8. **FAQ Accordion:** Keyboard-accessible disclosure items covering verified app details.
9. **Legal & About Views + 404 Handling:** Client-side routes (`/privacy`, `/terms`, `/about`, `/404`) and `public/404.html`, presenting reviewed, deployment-ready Privacy Policy (`Effective Date: November 10, 2026`), Terms of Use, and About SpacedRep pages.

---

## Verified Android Capabilities Referenced

All feature claims on the website were verified directly against SpacedRep's codebase (`FsrsWeights.kt`, `FsrsEngine.kt`, `AnalyticsCalculator.kt`, `ThemeTokens.kt`, `NotificationSettingsScreen.kt`, `LegalScreens.kt`, `FEATURE_INVENTORY.md`):
- 21-parameter FSRS-6 engine with 4 recall ratings (`Relearn`, `Hard`, `Good`, `Easy`), configurable Target Retention (`80%–95%`), and Maximum Interval (`1–36,500 days`)
- Historical `"Date last revised"` topic scheduling (`Today`, `Yesterday`, `1 Week Ago`, custom past dates, `"Not revised yet"`) without fake logs
- Project organization, notes, search, sort/filter, batch multi-select, quick rescheduling, progress reset, swipeable 4-tab `HorizontalPager`, Calendar grid, and Material 3 Adaptive foldable/tablet layouts
- 52-week heatmap derived from historical review logs (`"Last active"` badge), 14-day trend, grade & mastery breakdown, 7D/30D forecast, streaks, insights, and review history modal
- 8 theme presets, Light/Dark/System modes, 8 accents, font scale options, density, reduced animations, haptic feedback
- 3 notification categories with 6 bundled original WAV sounds, audio previews, and boot/timezone-aware WorkManager rescheduling
- Offline-first Room SQLite (`spacedrep.db`), Storage Access Framework `.json` backup/restore, and one-tap local data erase

---

## Independent Deployment Guide (For Future Use)

Because hosting and domain setup are intentionally left for you to manage independently, the compiled `website/dist/` directory is completely self-contained static HTML, CSS, JavaScript, WebP screenshots, and favicons. You can deploy `website/dist/` later to any static host of your choice:

- **Vercel / Netlify / Cloudflare Pages:**
  - Connect your repository later (when you set one up), set **Root Directory** to `website`, **Build Command** to `npm run build`, and **Output Directory** to `dist`.
  - Add a SPA rewrite rule redirecting unknown routes to `/index.html` (or let `/404.html` handle missing static paths) if direct refreshes on `/privacy`, `/terms`, or `/about` are needed without a rewrite rule.
- **GitHub Pages (Static Upload / Actions):**
  - Upload the contents of `website/dist/` to your Pages branch or configure a workflow with `working-directory: website` and artifact path `website/dist`. Notice if hosting under a subpath (`https://<user>.github.io/<repo>/`), set `base: '/<repo>/'` in `website/vite.config.ts` prior to building.

---

## Remaining Notes Before Going Public

- **Legal Document Hosting & Store Links:** Both `Privacy Policy` and `Terms of Use` pages (on the website and in `docs/legal/`) are finalized (`Effective Date: November 10, 2026`) and ready for static HTTPS hosting. Paste the live Privacy Policy URL into Google Play Console once deployed.
- **Store Download Link:** No Play Store URL or `.apk` download button is currently shown because SpacedRep has not yet been published on Google Play; when live, add the verified Play Store badge cleanly in `HeroSection.tsx`.
