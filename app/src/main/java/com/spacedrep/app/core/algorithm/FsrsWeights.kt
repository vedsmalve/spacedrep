package com.spacedrep.app.core.algorithm

object FsrsWeights {
    // Official verified 21 weights recovered from the production Review (fred.tasks) application:
    val DEFAULT = doubleArrayOf(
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
    )
}
