# SpacedRep Design System & Personalization Architecture

**Application:** SpacedRep (`com.spacedrep.app`)  
**Design Version:** 3.0.0 (Multi-Theme Design Token Engine)  
**Date:** November 10, 2026

---

## 1. Visual Philosophy & Token Architecture

SpacedRep uses a centralized Jetpack Compose design-token system (`LocalSpacedRepTokens` defined in `ThemeTokens.kt` and provided via `SpacedRepTheme`) so every screen, bottom sheet, dialog, heatmap cell, chart, and empty state responds consistently to user customization without hardcoded screen-level colors.

### Complete Customization Controls (`Settings -> Appearance & Personalization`)
1. **8 Original Theme Presets** (each supporting full Light and Dark variants):
   - **Productive:** Calm Slate Indigo & Sky tones (`#4F46E5` / `#0EA5E9`).
   - **Minimal:** High-contrast neutral monochrome (`#18181B` / `#F7F7F8` light, `#E4E4E7` / `#09090B` dark).
   - **Matrix:** Dark carbon obsidian with digital emerald accents (`#00E676` / `#050806`), plus crisp daylight emerald light fallback.
   - **AMOLED:** Pure `#000000` black surfaces for OLED displays with sharp border delineation.
   - **Ocean:** Coastal deep blue and turquoise (`#0284C7` / `#06B6D4`).
   - **Forest:** Muted botanical sage & emerald greens (`#15803D` / `#0D9488`).
   - **Sunset:** Warm amber, terracotta orange, and muted rose (`#D97706` / `#E11D48`).
   - **Material You:** Android 12+ (`API 31+`) system wallpaper dynamic colors (`dynamicLightColorScheme` / `dynamicDarkColorScheme`), gracefully falling back on older OS builds.
2. **Brightness Modes:** `System Default`, `Always Light`, `Always Dark`.
3. **Accent Color Overrides & Dynamic Color Toggle:** 8 accessible color swatches with automatic luminance-based `onPrimary` contrast calculation.
4. **Typography Scaling:** App-level `Small (0.9x)`, `Default (1.0x)`, `Large (1.12x)`, and `Extra Large (1.24x)` font scaling layered over Android system font scale.
5. **Layout Density:** `Comfortable` (`16.dp` padding, `16.dp` radii) vs `Compact` (`11.dp` padding, `12.dp` radii).
6. **Motion & Tactile Controls:** `Reduced Animations` toggle (`0ms` pager/sheet transitions) and `Haptic Feedback` toggle.
7. **Live Preview & Restore Defaults:** Interactive preview card renders theme/density/accent changes live before leaving Appearance Settings.

---

## 2. Color Tokens

### 2.1 Brand Palette
| Token | Hex | Role |
| :--- | :--- | :--- |
| `SpacedRepPrimary` | `#4F46E5` | Primary actions, selected navigation items, active chips |
| `SpacedRepPrimaryVariant` | `#4338CA` | Hover/pressed container text |
| `SpacedRepPrimaryLight` | `#6366F1` | Primary accent in dark theme |
| `SpacedRepSecondary` | `#0EA5E9` | Highlights, secondary stats, information badges |
| `SpacedRepAccent` | `#8B5CF6` | Sub-arcs in launcher icon and data highlights |

### 2.2 Neutral Surfaces & Typography
| Element | Light Theme | Dark Theme |
| :--- | :--- | :--- |
| **Scaffold / Background** | `#F8FAFC` (Slate 50) | `#090D16` (Deep Slate Black) |
| **Card / Sheet Surface** | `#FFFFFF` (Pure White) | `#111827` (Slate 900) |
| **Surface Variant** | `#F1F5F9` (Slate 100) | `#1E293B` (Slate 800) |
| **Card Borders** | `#E2E8F0` (Slate 200) | `#334155` (Slate 700) |
| **Primary Text** | `#0F172A` (Slate 900) | `#F8FAFC` (Slate 50) |
| **Secondary Text** | `#64748B` (Slate 500) | `#94A3B8` (Slate 400) |

### 2.3 Semantic Accents
| Grade / Stage | Token | Hex | Meaning |
| :--- | :--- | :--- | :--- |
| **Again / Overdue** | `RatingAgainColor` | `#EF4444` | Recall failure, lapsed topic |
| **Hard / Learning** | `RatingHardColor` | `#F59E0B` | Challenging recall, consolidation |
| **Good / Developing**| `RatingGoodColor` | `#10B981` | Optimal recall, developing memory |
| **Easy / Mastered** | `RatingEasyColor` | `#3B82F6` | Perfect recall, long-term stability |

---

## 3. Navigation Architecture

A balanced **4-destination bottom navigation bar** paired with `HorizontalPager` gesture swipe navigation and a top-right Home shortcut for the Calendar:

```
┌──────────────────────────────────────────────────────────┐
│ [SpacedRep]                                  🔥 3d   [📅]│  Top Bar (Home)
├──────────────────────────────────────────────────────────┤
│                                                          │
│  [ Today's Study Load: 4 Reviews Due ]                   │  Hero Card
│  [ ▶ Start Review Session ]                              │
│                                                          │
│  7-Day Scheduled Workload                                │  Forecast Mini-Bar
│  [Mon: 2] [Tue: 4] [Wed: 1] [Thu: 0] [Fri: 3] ...        │
│                                                          │
│  Due Today Topics (4)                                    │  Topic List
│  • Dijkstra's Algorithm (Computer Science)               │
│                                                          │
├──────────────────────────────────────────────────────────┤
│     [Home (● 4)]     [Topics]     [Analytics]    [Settings]│  4-Tab Pager Bar
└──────────────────────────────────────────────────────────┘
```

1. **Home (Page 0):** Focuses on today's due/overdue revision queue, streak pill, quick review session launcher, 7-day preview, and Calendar shortcut (`Screen.Calendar`).
2. **Topics (Page 1):** Full catalog management, instant search, status chips (`All`, `Unseen`, `Learning`, `Developing`, `Mastered`), project management, batch multi-select, and FAB.
3. **Analytics (Page 2):** Full data dashboard with timeframe filters, theme-aware 52-week heatmap, "Last active" badge, 14-day historical trend, rating/mastery breakdowns, forecast, insights, and review history.
4. **Settings (Page 3):** Free & unrestricted configuration: Appearance & Personalization, Notification Customization, FSRS parameters, Study Guide, SAF JSON backup/restore, Privacy & Legal, and Developer Credits (`Developed by Ved`).

---

## 4. Reusable Component Specifications

- **`MetricStatCard`:** 16.dp corner radius, subtle outlined border, circular icon badge with 12% alpha tint, bold metric number, and secondary context caption.
- **`TopicItemCard`:** Card surface with left mastery-colored border accent, project badge with ellipsis truncation, relative due date label, and study trigger checkbox.
- **`ActivityHeatmapCard`:** Horizontal scrollable matrix with 52 column groups, 4.dp cell spacing, rounded 3.dp square cells, and a 5-level intensity gradient.
- **`AddEditTopicSheet` / `ConfidenceRatingSheet`:** Bottom sheets centered inside wide windows (`sheetMaxWidth` `640.dp`/`680.dp`), with 2-column / 2×2 grid adaptation on wide/landscape displays, `.verticalScroll()`, `.navigationBarsPadding()`, and `.imePadding()` to guarantee control accessibility above software keyboards.

---

## 5. Responsive & Adaptive Architecture (`AdaptiveSpec.kt` & `AdaptiveComponents.kt`)

- **Centralized Adaptive Context (`SpacedRepAdaptiveInfo`):** Provided once at root via `ProvideSpacedRepAdaptiveInfo` backed by Jetpack Material 3 Adaptive (`currentWindowAdaptiveInfo()`), WindowSizeClass, `BoxWithConstraints`, and Jetpack WindowManager (`WindowInfoTracker.windowLayoutInfo`).
- **5 Width Tiers:** `COMPACT` (`<600dp`, including `isNarrowPhone <360dp`), `MEDIUM` (`600–839dp`), `EXPANDED` (`840–1199dp`), `LARGE` (`1200–1599dp`), and `EXTRA_LARGE` (`>=1600dp`).
- **3 Height Tiers:** `COMPACT` (`<480dp` landscape phones/split-screen), `MEDIUM` (`480–899dp`), `EXPANDED` (`>=900dp`).
- **Dynamic Navigation Chrome (`MainActivity.kt`):** Switches automatically between bottom `NavigationBar` (Compact portrait) and vertical-scrollable `NavigationRail` (Medium/Expanded/Large/Extra-Large or Compact-Height Landscape) with coordinated `consumeWindowInsets`.
- **Foldable Posture & Hinge Avoidance:** Computes hinge bounds relative to `rootOriginWindowPx` and measures container `positionInWindow()` inside `AdaptiveTwoPane` (`BOOK` posture vertical fold) and `AdaptiveTabletopSplit` (`TABLETOP` posture horizontal fold) so interactive controls never straddle separating folds even behind `NavigationRail` or `TopAppBar`.
- **Accessibility Scaling & Dialog Safety:** Tracks combined `systemFontScale * appFontScaleMultiplier` (`isHighFontScale >= 1.30f`, `isExtremeFontScale >= 1.50f`) to reflow multi-column rows into `FlowRow`s / abbreviated labels, and defaults `AdaptiveTimePickerDialog` to scrollable horizontal/vertical `TimeInput` when height `< 520dp`.
