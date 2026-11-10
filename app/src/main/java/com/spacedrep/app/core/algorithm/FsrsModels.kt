package com.spacedrep.app.core.algorithm

enum class Rating(val value: Int, val label: String, val description: String) {
    AGAIN(1, "Relearn", "Felt completely lost and need to relearn the material"),
    HARD(2, "Hard", "Recalled the main ideas but struggled with specific details"),
    GOOD(3, "Good", "Generally confident, even if you made small mistakes"),
    EASY(4, "Easy", "Excellent recall, you already know the topic perfectly");

    companion object {
        fun fromValue(value: Int): Rating = entries.find { it.value == value } ?: GOOD
    }
}

enum class State(val value: Int) {
    NEW(0),
    LEARNING(1),
    REVIEW(2),
    RELEARNING(3);

    companion object {
        fun fromValue(value: Int): State = entries.find { it.value == value } ?: NEW
    }
}

enum class MasteryLevel(val value: Int, val label: String) {
    UNSEEN(0, "Unseen"),
    LEARNING(1, "Learning"),
    DEVELOPING(2, "Developing"),
    MASTERED(3, "Mastered");

    companion object {
        fun fromScheduledDays(days: Int): MasteryLevel = when {
            days > 21 -> MASTERED
            days > 6 -> DEVELOPING
            days > 1 -> LEARNING
            else -> UNSEEN
        }
    }
}

data class FsrsResult(
    val stability: Double,
    val difficulty: Double,
    val scheduledDays: Int,
    val elapsedDays: Int,
    val state: State,
    val nextPracticeDate: Long,
    val reviewCount: Int
)
