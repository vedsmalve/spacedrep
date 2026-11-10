# SpacedRep Analytics & Statistics Specification

**Application:** SpacedRep (`com.spacedrep.app`)  
**Specification Version:** 3.0.0  
**Date:** November 10, 2026  
**Status:** Implemented & Verified on Physical Device (Android 13 / OnePlus Nord CE)

---

## 1. Overview & Architecture

SpacedRep provides a comprehensive, data-driven analytics and statistics dashboard. Every metric, chart, heatmap cell, and insight is strictly derived from actual SQLite records stored in `spacedrep.db` (`review_logs` and `topics` tables). There are no fabricated metrics or decorative mock data.

The analytics architecture follows an offline-first reactive pipeline:
1. **Source of Truth:** Room database tables `topics` and `review_logs`.
2. **Repository Stream:** `TopicRepository.getAllReviewLogs(): Flow<List<ReviewLogEntity>>` and `TopicRepository.getAllTopics(): Flow<List<Topic>>`.
3. **Reactive Computation Engine:** `AnalyticsCalculator.calculate(allTopics, allLogs, timeframe, selectedProject)`.
4. **State Flow:** `TasksViewModel.analyticsDashboardData: StateFlow<AnalyticsDashboardData>` exposed to `AnalyticsScreen` and `HomeScreen`.

---

## 2. Analytics Domains & Metrics

### 2.1 Overview Key Metrics
- **Total Reviews:** Cumulative count of reviews completed within the selected timeframe and project scope.
- **Current Streak:** Number of consecutive calendar days with at least one qualifying review recorded. Streak counts today if active, or yesterday if today has not yet been completed.
- **Longest Historical Streak:** Maximum unbroken sequence of daily study days across all historical records.
- **Total Active Study Days:** Count of unique calendar days (`LocalDate`) containing at least one recorded review.
- **Overall Mastery Percentage:** Percentage of topics whose FSRS stability/scheduled days place them in the `Mastered` stage ($> 21\text{ days}$).
- **Retention Rate Percentage:** Proportion of reviews rated either `Good` (3) or `Easy` (4) relative to total reviews completed ($R = \frac{N_{\text{Good}} + N_{\text{Easy}}}{N_{\text{Total}}} \times 100\%$). Aligned with FSRS target retention.
- **Average Daily Reviews:** Total reviews divided by active or covered days in the selected timeframe.
- **Average Weekly Reviews:** $\text{Average Daily Reviews} \times 7$.

### 2.2 Timeframe Filtering
The analytics dashboard supports instantaneous filtering across 7 timeframe windows:
1. **Today:** Single-day review activity.
2. **Last 7 Days:** Immediate weekly cadence.
3. **Last 30 Days:** Monthly retention and workload cycle.
4. **Last 90 Days:** Quarterly study progression.
5. **Last 6 Months (180 Days):** Long-term spaced repetition stability.
6. **Last 12 Months (365 Days):** Annual overview.
7. **All Time:** Complete historical archive.

### 2.3 GitHub-Style Study Activity Heatmap
A 52-week weekday-aligned (Monday–Sunday) scrollable grid visualizing daily study intensity strictly from valid historical `review_logs` ($0 < \text{reviewDate} \le \text{now}$):
- **Recorded Activity Only:** Adding topics or retrospective creation dates NEVER fabricates heatmap activity.
- **Timezone & DST Aware:** Accepts explicit `ZoneId` and current epoch boundaries cleanly; handles midnight crossovers (`23:59:59` vs `00:00:01`), month ends, year boundaries, and leap years (`2024-02-29`).
- **Authoritative "Last Active" Badge:** Displays exact date and relative offset of the latest qualifying historical review log (`No activity recorded yet` when 0 logs exist; today remains empty when 0 reviews logged today).
- **Theme-Responsive Gradient:** Heatmap intensities `0..4` derive dynamically from `LocalSpacedRepTokens.current.heatmapColors`, matching all 8 presets in both Light and Dark modes without relying on `isSystemInDarkTheme()`.
- **Intensity Scale:** `0` = 0 reviews, `1` = 1–2, `2` = 3–5, `3` = 6–10, `4` = 11+ reviews.

**Interactive Inspection:** Tapping any heatmap cell opens a detail card displaying the formatted date (`EEEE, MMMM d, yyyy`), exact review count, and completion status. Heatmap horizontal scroll consumes edge overscroll so scrubbing does not accidentally trigger `HorizontalPager` tab flips.

### 2.4 Historical 14-Day Trend & Period Summaries
- **Period Workload Strip:** Displays `Today` review count, `7-Day` review count, `Due Now` topic count, and `Overdue` topic count.
- **14-Day Historical Review Trend Card:** Plots daily review bars alongside a recall retention % overlay strictly from `review_logs` (`Recorded` badge, zero interpolated data).

### 2.5 Recall Confidence Rating Analytics
Exposes the distribution of user feedback grades across the 4 FSRS ratings:
1. **Again (Relearn):** Failed recall, resets stability to short-term recovery.
2. **Hard:** Successful recall with high friction, modest interval growth.
3. **Good:** Optimal recall, standard exponential interval increase.
4. **Easy:** Instantaneous perfect recall, accelerated interval expansion.

Visualized through a multi-segmented proportional horizontal bar and individual rating count cards with percentage breakdowns.

### 2.5 Topic Mastery Stage Distribution
Topics are categorized into 4 scientifically validated intervals:
- **Unseen:** `scheduledDays <= 1` (New or recently reset)
- **Learning:** `2 <= scheduledDays <= 6` (Early consolidation)
- **Developing:** `7 <= scheduledDays <= 21` (Intermediate retention)
- **Mastered:** `scheduledDays > 21` (Long-term synaptic potentiation)

### 2.6 Workload Forecast (Next 7 & 30 Days)
Calculates future review demand based on actual stored `nextPracticeDate` timestamps:
- **7-Day View:** Bar columns with daily scheduled counts and weekday labels.
- **30-Day View:** Compressed multi-bar distribution indicating upcoming workload spikes and lulls.

### 2.7 Project Performance Comparison
For users with multiple study subjects (e.g. Computer Science, Anatomy, Languages):
- Topics per project.
- Mastered percentage per project.
- Due and overdue review counts.
- Cumulative review volume.

### 2.8 Automated Study Insights
Heuristic observations dynamically generated from stored data:
- **Optimal Retention Alert:** Triggers when empirical retention matches or exceeds FSRS target retention ($90\%$).
- **Recall Dip Warning:** Triggers if retention falls below $75\%$, advising retention adjustments.
- **Leech Detection:** Identifies topics with $\ge 2$ reviews stuck in `LEARNING` or `RELEARNING`, recommending concept decomposition.
- **Workload Spike Alert:** Warns if an upcoming day has $\ge 5$ reviews scheduled.
- **Peak Habit Day:** Discovers the user's most productive weekday based on historical volume.
