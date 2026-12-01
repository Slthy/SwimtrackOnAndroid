package com.aborsato.swimtrack.reaction

enum class Direction { LEFT, RIGHT }
data class TrialResult(val direction: Direction, val correct: Boolean, val reactionMs: Int?)
data class RoundScore(val medianCorrectMs: Int?, val correctTrials: Int, val trialCount: Int, val incorrectResponses: Int, val accuracy: Double)

fun balancedDirections(random: kotlin.random.Random): List<Direction> =
    (List(10) { Direction.LEFT } + List(10) { Direction.RIGHT }).shuffled(random)

fun scoreRound(results: List<TrialResult>): RoundScore {
    val times = results.filter { it.correct }.mapNotNull { it.reactionMs }.sorted()
    val median = when {
        times.isEmpty() -> null
        times.size % 2 == 1 -> times[times.size / 2]
        else -> (times[times.size / 2 - 1] + times[times.size / 2]) / 2
    }
    val correct = results.count { it.correct }
    return RoundScore(median, correct, results.size, results.size - correct, if (results.isEmpty()) 0.0 else correct.toDouble() / results.size)
}
