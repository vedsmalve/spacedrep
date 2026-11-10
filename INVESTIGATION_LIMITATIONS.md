# Investigation Limitations & Scope Documentation

**Date:** 2026-11-08  
**Reference Target:** `fred.tasks` (Review – Spaced Repetition)

---

## 1. Verified Aspects (High Confidence)
Through direct analysis of the production web bundle (`main.dart.js`, `v3.1.2`), `fsrs.html`, and client database schemas:
1. **Mathematical Algorithm**: The full 21-parameter FSRS-6 algorithm, decay formula, retention scaling, same-day reviews, stability, and difficulty updating were decompiled and extracted with 100% precision.
2. **Mastery Thresholds**: The exact conditions for `Unseen` ($\le 1\text{d}$), `Learning` ($2-6\text{d}$), `Developing` ($7-21\text{d}$), and `Mastered` ($> 21\text{d}$) were extracted directly from method `gvX()`.
3. **Database Schema**: The complete client SQLite schema for `tasks` and `user_settings` was recovered.
4. **User-Facing Copy & Workflows**: All UI strings, error states, empty states, confirmation dialogs, sorting modes, and filter options were extracted directly.
5. **Color Palette & Visual Design**: Specific hex colors (`#D84040`, `#B00020`, `#F9F7F4`, `#1E1E1E`, `#D32F2F`, `#F57C00`, `#388E3C`, `#1976D2`) were verified.

---

## 2. Inferred Aspects (Moderate Confidence)
1. **Cloud Sync Synchronization Protocol**: The reference app utilizes PowerSync syncing client-side SQLite with a remote PostgreSQL / Supabase cluster. For our clean-room application, we implement an independent offline-first backup and sync architecture with full JSON import/export, avoiding dependence on any proprietary PowerSync server credentials.
2. **Push Notification Delivery Mechanism**: In the original app, notifications are scheduled either locally on the Android device or triggered via cloud workers. In native Android, local scheduling using AndroidX `WorkManager` and `AlarmManager` is more reliable, private, and functions completely offline without server costs.

---

## 3. Unknown / Out-of-Scope Aspects
1. **Proprietary Backend Infrastructure**: The developer's private Supabase server database instance, private API keys, and server infrastructure are inaccessible and strictly out of scope. In accordance with clean-room reverse engineering standards, we do not reuse or attempt to connect to any private third-party servers.
2. **Proprietary App Store Billing IDs**: Google Play Billing product identifiers used by the original author belong to their Google Play developer console. Our implementation provides a mock test entitlement engine for local verification and clean abstraction for our own production billing configuration.
