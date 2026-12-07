# SpacedRep — Google Play Production & Policy Compliance Checklist

**Application:** SpacedRep (`com.spacedrep.app`)  
**Version Prepared:** `1.1.0` (`versionCode = 2`)  
**Target SDK:** `35` (`compileSdk 35`, `minSdk 26`)  
**Audit Date:** November 10, 2026

> **Compliance Notice:** SpacedRep is ready technically from a source, APK/AAB build, and internal disclosure perspective. **Production release on Google Play MUST remain blocked** until the external actions marked **Developer Action** (public HTTPS hosting URL verification, production upload keystore creation, and Play Console form submission) are completed by Ved. No automated claim of Google Play submission or legal certification is made here.

---

## 1. Implementation & Readiness Matrix

| Requirement Area | Details / Findings | Status Classification | Required Next Step |
| :--- | :--- | :---: | :--- |
| **Target API Level** | Built with `compileSdk 35` and `targetSdk 35` (Android 15). Verify Play Console active minimum target API deadline before upload. | ✅ **Completed in code** | Confirm no newer API deadline (e.g. API 36) took effect on your Play Console upload date. |
| **App ID & Versioning** | `com.spacedrep.app`, `versionCode = 2`, `versionName = "1.1.0"`. Debug suffix `.debug` isolated cleanly. | ✅ **Completed in code** | Keep `com.spacedrep.app` permanently for Play Store continuity. |
| **Ads & Monetization Declaration** | 100% free app: zero ad SDKs, zero Google Play billing SDKs, zero paywalls, zero subscriptions. Voluntary peer-to-peer creator tip via UPI (`spacedrep@upi`) in About & Support without unlocking any features or digital goods. Play Console declaration: **"No, my app does not contain ads"** and **"Free app (no in-app purchases)"**. | ✅ **Completed in code** | Select *"No ads"* and *"Free app (no in-app purchases)"* in Play Console. |
| **In-App Privacy Policy & Legal UI** | Accessible offline under `Settings -> Privacy & Legal`: Privacy Policy, Terms & Conditions, Data & Privacy Info, Open-Source Licenses, and Contact Developer (`mailto:vedsmalve@yahoo.com`). | ✅ **Completed in code** | None — works across all light/dark themes. |
| **Public Privacy Policy HTML Pages** | Responsive desktop/mobile HTML pages created in `docs/legal/` (`index.html`, `privacy-policy.html`, `terms-and-conditions.html`). | 📄 **Prepared — Requires hosting URL** | Deploy `docs/legal/` to HTTPS host (e.g., GitHub Pages) & paste verified live URL in Play Console -> App Content -> Privacy Policy. |
| **Data Safety Declaration** | Accurate inventory in `DATA_INVENTORY.md`: Zero data collected on developer servers, zero data shared with third parties. Optional user-controlled local SAF export disclosed cleanly. | 📄 **Prepared — Not submitted** | Complete Play Console Data Safety questionnaire declaring *"Does your app collect or share any of the required user data types? -> No"* (since developer servers collect/receive nothing). |
| **Account / Data Deletion** | App has no accounts (`no account creation required`). Full local deletion button (`Settings -> Delete All Local Study Data`) and uninstall/backup guidance provided in Privacy Policy & `docs/legal/index.html`. | ✅ **Completed in code** | In Play Console Data Safety, accurately select that the app does **not** allow account creation. |
| **Sensitive Permissions Review** | Only `POST_NOTIFICATIONS` (runtime Android 13+) and `RECEIVE_BOOT_COMPLETED` (local WorkManager rescheduling). Zero location, contacts, camera, microphone, storage, or exact-alarm permissions. | ✅ **Completed in code** | Zero restricted permission declaration forms needed! |
| **IARC Content Rating** | Pure educational productivity tool; no violence, user-generated public feeds, gambling, or ads. | 📄 **Prepared — Play Console action** | Complete IARC questionnaire under Play Console -> App Content -> Content Rating (~Expected: Everyone / PEGI 3). |
| **Target Audience** | Educational study utility designed for students & lifelong learners. Avoid declaring *"Specifically designed for children under 13"* unless targeting Kids category Families requirements. | 📄 **Prepared — Developer decision** | Select appropriate age bands (e.g., 13+ / Teens & Adults, or verify Families Policy if targeting <13) in Play Console. |
| **Release Build Optimization (R8)** | `isMinifyEnabled = true`, `isShrinkResources = true`, `lint { checkReleaseBuilds = true }`, ProGuard rules stripping debug logs. | ✅ **Completed in code** | Built and verified (`SpacedRep-release.apk` and `SpacedRep-release.aab`). |
| **Release App Signing (.aab)** | Conditional `signingConfigs.create("release")` reads from untracked root `keystore.properties` (never committed). Play App Signing recommended by Google Play. | ⚠️ **Requires developer action** | Run `keytool` locally to create `.jks` keystore, add untracked `keystore.properties`, build signed `bundleRelease`, enroll in **Google Play App Signing**. |
| **Crash & ANR Monitoring** | Zero external crash SDKs (to avoid leaking study notes). Play Console automatically captures Play Vitals (crash/ANR clusters from opted-in Play Store devices) once published. | 📄 **Prepared — Developer review** | Monitor Google Play Console -> Android Vitals after internal/closed test rollout. |
| **Store Listing Assets** | Developer contact `vedsmalve@yahoo.com`, motto *"Dedicated to all lifelong learners."*, verified production screenshots captured in [`play-store-assets/screenshots/phone/`](play-store-assets/screenshots/phone/) and [`play-store-assets/screenshots/large-screen/`](play-store-assets/screenshots/large-screen/) with [`manifest.md`](play-store-assets/screenshots/manifest.md). | ✅ **Completed & Staged** | Upload screenshots from `play-store-assets/screenshots/` directly to Play Console Store Listing. Prepare 512×512 app icon PNG and 1024×500 feature graphic. |

---

## 2. Exact Steps for Developer Before Play Console Release

### Step 1: Host Public Legal Pages (`docs/legal/`)
1. Host the contents of [`docs/legal/`](docs/legal/index.html) on an HTTPS server (for example, GitHub Pages, Cloudflare Pages, or Netlify).
2. Confirm anonymous HTTPS access works without login on desktop and mobile browsers:
   - `https://<your-domain>/legal/privacy-policy.html`
   - `https://<your-domain>/legal/terms-and-conditions.html`
3. Replace placeholder references if you update the Play Store URL later.

### Step 2: Configure Local Release Upload Signing Keystore (Outside Git / Version Control)
Run `keytool` from your JDK in a private folder **outside** or **gitignored** from the repository:
```powershell
keytool -genkeypair -v -keystore /path/to/your/spacedrep-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias spacedrep_upload
```
Then create an untracked `keystore.properties` in `SpacedRep (local workspace root)\keystore.properties` (make sure `.gitignore` excludes `keystore.properties` and `*.jks` / `*.keystore`!):
```properties
storeFile=/path/to/your/spacedrep-upload.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=spacedrep_upload
keyPassword=YOUR_KEY_PASSWORD
```
Then run `.\gradlew.bat bundleRelease` to produce a production-signed [`SpacedRep-release.aab`](app/build/outputs/bundle/release/).

### Step 3: Legal Review Confirmation (Completed)
Privacy Policy and Terms & Conditions (website views and [`docs/legal/`](docs/legal/index.html)) were reviewed by the developer and finalized (`Effective Date: November 10, 2026`) for public HTTPS hosting and Google Play Console linking. If distribution later targets jurisdictions requiring country-specific statutory addenda, update those disclosures before regional storefront expansion.
