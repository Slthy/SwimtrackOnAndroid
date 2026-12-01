package com.aborsato.swimtrack

import com.aborsato.swimtrack.data.PracticeOccurrence
import com.aborsato.swimtrack.data.SessionInput
import com.aborsato.swimtrack.data.WellnessInput
import com.aborsato.swimtrack.ui.athlete.validateSession
import com.aborsato.swimtrack.ui.athlete.validateWellness
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class WorkflowValidationTest {
    @Test fun wellnessMatchesApiBounds() {
        assertNull(validateWellness(WellnessInput("2026-11-04", 5, 5, 5, 8.0, 55)))
        assertNotNull(validateWellness(WellnessInput("2026-11-04", 11, 5, 5, 8.0, 55)))
    }
    @Test fun testRequiresStrokeAndTime() {
        val occurrence = PracticeOccurrence(id = "id", label = "Test", logType = "monday_test", activityDate = "2026-11-04", startsAt = "", sessionKind = "test")
        assertNotNull(validateSession(SessionInput(occurrence, 5, 5, null, null, null, null)))
        assertNull(validateSession(SessionInput(occurrence, 5, 5, "freestyle", 12.34, 18, 12)))
    }
}
