# Scheduling Algorithm Specification: FSRS-6 in Review

**Document Version:** 1.0.0  
**Verification Level:** **[Verified]** directly from decompiled Dart/JavaScript execution engine (`main.dart.js`, symbols `A.abK`, `A.a0R`, `A.ae3`, functions `b70`, `abc`, `FK`, `X8`, `Mi`, `Y0`).

---

## 1. Algorithm Overview

The reference application implements **FSRS-6 (Free Spaced Repetition Scheduler v6)**, a state-of-the-art DSR (Difficulty, Stability, Retrievability) spaced repetition model based on a power forgetting curve.

Unlike card-based flashcard algorithms (which feature multi-step sub-day learning steps like 1m, 10m), Review uses **continuous day-level scheduling**:
- `learningSteps = []` (Empty)
- `relearningSteps = []` (Empty)
- `enableFuzzing = false`
- Each review session (even the first) directly sets a date-based interval (in integer days).

---

## 2. Default FSRS-6 Model Weights ($w_0 \dots w_{20}$)

The exact 21 weights recovered from the production engine are:

```json
[
  0.2172,  // w0  - Initial Stability for Rating Again (1)
  1.1771,  // w1  - Initial Stability for Rating Hard (2)
  3.2602,  // w2  - Initial Stability for Rating Good (3)
  16.1507, // w3  - Initial Stability for Rating Easy (4)
  7.0114,  // w4  - Initial Difficulty intercept
  0.57,    // w5  - Initial Difficulty slope
  2.0966,  // w6  - Difficulty change multiplier (delta D)
  0.0069,  // w7  - Mean reversion weight towards D0(Good)
  1.5261,  // w8  - Stability recall gain intercept
  0.112,   // w9  - Stability power exponent for current S
  1.0178,  // w10 - Stability exponential gain factor on (1 - R)
  1.849,   // w11 - Stability lapse intercept
  0.1133,  // w12 - Stability lapse power exponent on Difficulty
  0.3127,  // w13 - Stability lapse power exponent on (S + 1)
  2.2934,  // w14 - Stability lapse exponential factor on (1 - R)
  0.2191,  // w15 - Hard penalty multiplier on stability gain
  3.0004,  // w16 - Easy bonus multiplier on stability gain
  0.7536,  // w17 - Short-term / elapsed < 1 day stability factor
  0.3332,  // w18 - Short-term rating offset
  0.1437,  // w19 - Short-term stability decay power
  0.2      // w20 - Decay factor parameter (DECAY = -w20 = -0.2)
]
```

---

## 3. Mathematical Formulations

### A. Power Forgetting Curve & Retrievability ($R$)

Given elapsed time $t$ (in days) since the last review and current stability $S$ (in days):

$$R(t, S) = \left(1 + \text{FACTOR} \cdot \frac{t}{S}\right)^{\text{DECAY}}$$

Where:
- $\text{DECAY} = -w_{20} = -0.2$
- The standard reference retention basis is $0.90$ (90%):
  $$\text{FACTOR} = 0.90^{1 / \text{DECAY}} - 1 = 0.90^{-5} - 1 \approx 0.69348$$

### B. Rating Mapping ($G$)
The four user confidence ratings map directly to integers $G \in \{1, 2, 3, 4\}$:
1. **Again / Relearn**: $G = 1$
2. **Hard**: $G = 2$
3. **Good**: $G = 3$
4. **Easy**: $G = 4$

### C. First Review (New / Unseen State)

When a topic is studied for the first time ($S = 0$, `state == 0`):
1. **Initial Stability $S_0(G)$**:
   $$S_0(G) = \max(w_{G-1}, 0.001)$$
   - Again ($G=1$): $S_0 = 0.2172$ days (rounds to 1 day interval)
   - Hard ($G=2$): $S_0 = 1.1771$ days (rounds to 1 day interval)
   - Good ($G=3$): $S_0 = 3.2602$ days (rounds to 3 days interval)
   - Easy ($G=4$): $S_0 = 16.1507$ days (rounds to 16 days interval)

2. **Initial Difficulty $D_0(G)$**:
   $$D_0(G) = \text{clamp}\left(w_4 - \exp(w_5 \cdot (G - 1)) + 1, 1.0, 10.0\right)$$
   - Again: $D_0(1) = 7.0114 - 1 + 1 = 7.01$
   - Hard: $D_0(2) = 7.0114 - \exp(0.57) + 1 \approx 6.24$
   - Good: $D_0(3) = 7.0114 - \exp(1.14) + 1 \approx 4.88$
   - Easy: $D_0(4) = 7.0114 - \exp(1.71) + 1 \approx 2.48$

---

### D. Subsequent Review — Difficulty Update ($D$)

During a review session on an existing topic with current difficulty $D$:

1. Compute delta difficulty:
   $$\Delta D = -w_6 \cdot (G - 3) = -2.0966 \cdot (G - 3)$$
2. Linear difficulty update with boundary damping:
   $$D_{\text{linear}} = D + \Delta D \cdot \frac{10 - D}{9}$$
3. Apply mean reversion towards initial Good difficulty $D_0(3)$:
   $$D_{\text{new}} = \text{clamp}\left(w_7 \cdot D_0(3) + (1 - w_7) \cdot D_{\text{linear}}, 1.0, 10.0\right)$$
   Where $w_7 = 0.0069$.

---

### E. Subsequent Review — Stability Update ($S$)

Let $t$ be elapsed days since last review, $R = R(t, S)$ be current retrievability, and $D$ be current difficulty:

#### Case 1: Successful Recall ($G \in \{2, 3, 4\}$ — Hard, Good, Easy)
$$h = \begin{cases} w_{15} = 0.2191 & \text{if } G = 2 \text{ (Hard)} \\ 1.0 & \text{otherwise} \end{cases}$$
$$e = \begin{cases} w_{16} = 3.0004 & \text{if } G = 4 \text{ (Easy)} \\ 1.0 & \text{otherwise} \end{cases}$$

$$S_{\text{success}} = S \cdot \left(1 + \exp(w_8) \cdot (11 - D) \cdot S^{-w_9} \cdot \left(\exp((1 - R) \cdot w_{10}) - 1\right) \cdot h \cdot e\right)$$
$$S_{\text{new}} = \max(S_{\text{success}}, 0.001)$$

#### Case 2: Lapse / Failed Recall ($G = 1$ — Relearn)
$$S_{\text{lapse}} = w_{11} \cdot D^{-w_{12}} \cdot \left((S + 1)^{w_{13}} - 1\right) \cdot \exp((1 - R) \cdot w_{14})$$
$$S_{\text{relearn}} = \min\left(S_{\text{lapse}}, \frac{S}{\exp(w_{17} \cdot w_{18})}\right)$$
$$S_{\text{new}} = \max(S_{\text{relearn}}, 0.001)$$

---

### F. Short-Term / Same-Day Review ($t < 1$ Day)

When a review occurs before 1 full day has elapsed:
$$r = \exp(w_{17} \cdot (G - 3 + w_{18})) \cdot S^{-w_{19}}$$
$$S_{\text{new}} = \max\left(S \cdot (G \in \{3, 4\} ? \max(r, 1.0) : r), 0.001\right)$$

---

### G. Next Scheduled Interval Calculation ($I$)

Given stability $S$, target retention $r_{\text{desired}}$ (default $0.90$), and maximum interval $M$:

$$I = \text{round}\left(\frac{S}{\text{FACTOR}} \cdot \left(r_{\text{desired}}^{1 / \text{DECAY}} - 1\right)\right)$$
$$\text{interval} = \text{clamp}(I, 1, M)$$

When $r_{\text{desired}} = 0.90$, the formula simplifies cleanly:
$$\text{interval} = \text{clamp}(\text{round}(S), 1, M)$$

Next practice date:
$$\text{next\_practice\_date} = \text{current\_date} + \text{interval days}$$

---

## 4. Topic Mastery Transitions

Mastery level is directly derived from `scheduledDays` ($I$):

| State Enum | UI Display | Color | Condition |
| :--- | :--- | :--- | :--- |
| `0` | **Unseen** | `#757575` (Gray) | Never reviewed or $\text{scheduledDays} \le 1$ |
| `1` | **Learning** | `#F57C00` (Amber) | $1 < \text{scheduledDays} \le 6$ |
| `2` | **Developing** | `#1976D2` (Blue) | $6 < \text{scheduledDays} \le 21$ |
| `3` | **Mastered** | `#388E3C` (Green) | $\text{scheduledDays} > 21$ |

**Decompiled Source Verification:**
```javascript
gvX() {
    var s = this.scheduledDays;
    if (s > 21) return Mastered;
    if (s > 6) return Developing;
    if (s > 1) return Learning;
    return Unseen;
}
```

---

## 5. Verification Matrix Against Anki / Open-Spaced-Repetition

The implementation in Review is fully compliant with the official open-source FSRS-6 specification (`open-spaced-repetition/fsrs4anki/wiki/The-Algorithm`), customized specifically for whole-topic note review rather than sentence flashcards.
