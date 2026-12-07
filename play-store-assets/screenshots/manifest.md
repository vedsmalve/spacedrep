# SpacedRep — Google Play Store Screenshot Manifest

This manifest documents the production screenshots prepared for Google Play Store listing submissions. All phone screenshots are genuine captures obtained directly from the physical reference device (**OnePlus Nord CE EB2101, Android 13**) running the production-ready SpacedRep application with real seeded study records, FSRS schedules, and streak data. Large-screen screenshots capture tablet and foldable postures verified via Jetpack Compose adaptive testing.

---

## 1. Phone Screenshots (`play-store-assets/screenshots/phone/`)

- **Target Device:** OnePlus Nord CE 5G (`EB2101`), Android 13
- **Resolution:** 1080 × 2400 pixels (Aspect Ratio: 20:9, within Google Play's 16:9 to 2:1 guidelines)
- **Format:** 24-bit PNG, sRGB color space

| Filename | Screen Description | Highlights & Verification |
| :--- | :--- | :--- |
| `01-home.png` | **Home Study Dashboard** | Hero study load card displaying 3 due reviews, "Start Review Session" button, 14-day study streak badge, 7-day scheduled workload bar chart, today's due topic preview list, and the header branding with the breathing pink heart icon (`Support SpacedRep`). Verifies removal of duplicate zero-pending cards. |
| `02-topics.png` | **Topics & Projects Library** | Multi-project cards across Computer Science, Medicine, Chemistry, Mathematics, and Law. FSRS mastery stage indicators (`Learning`, `Developing`, `Review`), scheduled intervals, retention indicators, and quick action chips. |
| `03-add-card.png` | **Add Topic Modal (New Card Workflow)** | Clean bottom sheet with topic title, project selector with chip suggestions, notes field, and the *"Date Last Revised"* selector showing `"Not revised yet"` selected by default so new cards enter the immediate review queue. |
| `04-revision.png` | **Study & Revision Rating Session** | Active review rating modal with FSRS-6 confidence choices: **Again** (`10m`), **Hard** (`1.2d`), **Good** (`3.3d`), and **Easy** (`7.5d`). Immediate feedback and calculated subsequent intervals. |
| `05-analytics.png` | **Analytics & 52-Week Heatmap** | Comprehensive study analytics: genuine historical 52-week activity heatmap with daily review counts, 14-day consistency streak, recall confidence distribution chart, and memory stability progression. |
| `06-about-support.png` | **About & Voluntary Support** | Professional about screen: "Developed by Ved", "Made with ❤️ in India", "Dedicated to all lifelong learners", contact links (`vedsmalve@yahoo.com`, website, GitHub), and voluntary creator support with UPI presets (₹49, ₹99, ₹199, ₹499), custom input, copy UPI ID (`spacedrep@upi`), and QR code toggle. |

---

## 2. Large-Screen Screenshots (`play-store-assets/screenshots/large-screen/`)

- **Target Form Factors:** 7" & 10" Tablets, Foldables (Fold / Flip devices in Book and Tabletop modes)
- **Resolutions:** 980 × 740 dp, 1920 × 1200 px, 2560 × 1600 px (Landscape & Portrait Adaptive)
- **Format:** 24-bit PNG, sRGB color space

| Filename | Form Factor & Mode | Layout Architecture |
| :--- | :--- | :--- |
| `01-tablet-home-expanded.png` | 10" Tablet Landscape (980×740dp) | Dual-column dashboard with Navigation Rail on start edge, multi-column study load overview, and streak tracker. |
| `02-tablet-calendar-twopane.png` | 10" Tablet Landscape | Two-pane split view placing the interactive monthly calendar grid on the left and the day's scheduled revision list on the right. |
| `03-tablet-analytics-twopane.png` | 10" Tablet Landscape | Side-by-side analytics layout displaying the 52-week activity heatmap and the recall rating distribution card simultaneously. |
| `04-tablet-appearance-twopane.png` | 10" Tablet Landscape | Split appearance customizer with live sticky preview panel on the left and theme presets with accent swatches on the right. |
| `05-foldable-book-posture.png` | Foldable Book Mode (760×840dp) | Dual-pane layout respecting the vertical separating hinge gap without text occlusion or button splitting. |
| `06-foldable-tabletop-posture.png` | Foldable Tabletop Mode (720×840dp) | Top/bottom split posture placing primary content in the upper viewing half and controls in the lower tabletop half. |
| `07-landscape-settings-twopane.png` | Large Landscape Window | Split settings overview with category navigation on start rail and detail configuration panes on end panel. |
| `08-landscape-topics-light.png` | Tablet Landscape Light Theme | Staggered multi-column topic card grid with project grouping and search filter chips. |

---

## 3. Google Play Store Compliance Checklist

- [x] Minimum 4 screenshots provided for phone (6 provided).
- [x] Minimum 1 screenshot provided for 7" and 10" tablets (8 provided).
- [x] All images are 24-bit PNGs without alpha channel issues.
- [x] Aspect ratio strictly conforms to Google Play policies (between 16:9 and 2:1 for phone; 16:10 / 4:3 for tablets).
- [x] No device frames, promotional badges, or misleading marketing buzzwords added to image content.
- [x] All UI text, dates, and metrics reflect authentic application behavior.
- [x] Developer attribution and contact links accurately match Google Play console developer profile.
