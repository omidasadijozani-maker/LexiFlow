package com.omid.lexiflow.data

import kotlin.math.max
import kotlin.math.roundToInt

enum class Rating { AGAIN, HARD, GOOD, EASY }

/** Anki-inspired SM-2 scheduling with a visible five-box Leitner position. */
object Scheduler {
    private const val DAY = 86_400_000L

    fun grade(card: Flashcard, rating: Rating, now: Long = System.currentTimeMillis()): Flashcard {
        var ease = card.ease
        var reps = card.repetitions
        var lapses = card.lapses
        var interval = card.intervalDays

        when (rating) {
            Rating.AGAIN -> {
                reps = 0
                interval = 0
                ease = max(1.3, ease - 0.20)
                lapses += 1
            }
            Rating.HARD -> {
                interval = if (interval == 0) 1 else max(1, (interval * 1.2).roundToInt())
                ease = max(1.3, ease - 0.15)
                reps += 1
            }
            Rating.GOOD -> {
                interval = when (reps) {
                    0 -> 1
                    1 -> 3
                    else -> max(interval + 1, (interval * ease).roundToInt())
                }
                reps += 1
            }
            Rating.EASY -> {
                interval = when (reps) {
                    0 -> 4
                    1 -> 7
                    else -> max(interval + 2, (interval * ease * 1.3).roundToInt())
                }
                ease += 0.15
                reps += 1
            }
        }
        val nextBox = when (rating) {
            Rating.AGAIN -> 1
            Rating.HARD -> max(1, card.box)
            Rating.GOOD -> minOf(5, card.box + 1)
            Rating.EASY -> minOf(5, card.box + 2)
        }
        return card.copy(
            box = nextBox, ease = ease, repetitions = reps, lapses = lapses,
            intervalDays = interval,
            dueAt = now + (if (rating == Rating.AGAIN) 10 * 60_000L else interval * DAY)
        )
    }
}
