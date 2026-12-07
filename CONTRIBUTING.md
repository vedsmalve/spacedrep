# Contributing to SpacedRep

Thank you for your interest in contributing to **SpacedRep**! SpacedRep is a 100% free, ad-free, offline-first spaced-repetition Android application powered by the FSRS-6 algorithm.

## Core Principles

1. **Free & Accessible:** Never introduce advertisements, paid subscriptions, paywalls, or feature lockouts.
2. **Offline-First & Privacy-Respecting:** Never add third-party analytics, crash-reporting SDKs, or cloud trackers.
3. **FSRS-6 Accuracy:** Preserve the mathematical integrity of `FsrsEngine` and existing user study schedules.
4. **Backward Compatibility:** Preserve Room database schemas (`AppDatabase.kt`) and provide tested Room migrations for any schema changes.

## Development Setup

### Prerequisites
- **JDK:** Java 17 or Java 21
- **Android SDK:** Compile SDK 35, Min SDK 26 (`local.properties` with `sdk.dir=...` — use `local.properties.example` as a template)
- **Node.js:** v20+ (only needed if modifying `website/`)

### Building & Testing Android App
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew lintDebug

# Build debug APK
./gradlew assembleDebug
```

### Building & Testing Website (`website/`)
```bash
cd website
npm ci
npm run build
```

## Pull Request Process

1. Fork the repository and create a feature branch from `main`.
2. Keep changes focused and modular; include unit tests for business logic, FSRS, or update-system changes.
3. Verify `./gradlew testDebugUnitTest` and (if touching `website/`) `npm run build` pass cleanly.
4. Never commit `local.properties`, `keystore.properties`, `*.jks`, `*.keystore`, `*.p12`, or personal `.db` backups.
5. Open a Pull Request using the PR template and clearly describe what changed and how it was tested.
