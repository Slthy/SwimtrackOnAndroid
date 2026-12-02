package com.aborsato.swimtrack

import com.aborsato.swimtrack.reaction.*
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReactionScoringTest {
    @Test fun roundAlwaysBalancesDirections() {
        val cues = balancedDirections(Random(42))
        assertEquals(20, cues.size); assertEquals(10, cues.count { it == Direction.LEFT }); assertEquals(10, cues.count { it == Direction.RIGHT })
    }
    @Test fun scoreUsesMedianCorrectTimeAndCountsErrors() {
        val score = scoreRound(listOf(TrialResult(Direction.LEFT, true, 300), TrialResult(Direction.RIGHT, false, null), TrialResult(Direction.LEFT, true, 500)))
        assertEquals(400, score.medianCorrectMs); assertEquals(2, score.correctTrials); assertEquals(1, score.incorrectResponses)
    }
    @Test fun allIncorrectHasNoMedian() { assertNull(scoreRound(List(20) { TrialResult(Direction.LEFT, false, null) }).medianCorrectMs) }
}
