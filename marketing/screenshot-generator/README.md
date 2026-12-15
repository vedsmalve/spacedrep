# SpacedRep Google Play Store Screenshot Generator

Generates all 18 publication-ready Play Store PNG assets under `marketing/play-store-screenshots/` from genuine captured Android application screenshots (never fabricated UI or AI-generated mockups):

- **Phone (`1080 × 1920`):** `marketing/play-store-screenshots/phone/01..06_*.png`
- **Tablet (`2560 × 1600`):** `marketing/play-store-screenshots/tablet/01..06_*.png`
- **Foldable (`1840 × 2208`):** `marketing/play-store-screenshots/foldable/01..06_*.png`

## Prerequisites
1. Capture genuine app screenshots onto your connected Android device / emulator using:
   ```powershell
   .\gradlew.bat connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.spacedrep.app.V120MarketingAndAdaptiveUiTest" --no-daemon
   adb pull /sdcard/Pictures/SpacedRepV120 marketing/raw-captures
   ```
2. Node.js 20+ with Playwright (uses installed Microsoft Edge / Chrome channel offline or Playwright Chromium).

## Regenerate All 18 Screenshots
```powershell
cd marketing/screenshot-generator
npm install
npm run generate
```
