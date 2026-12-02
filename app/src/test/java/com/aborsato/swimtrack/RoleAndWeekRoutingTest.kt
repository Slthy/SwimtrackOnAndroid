package com.aborsato.swimtrack

import com.aborsato.swimtrack.ui.app.historyRange
import com.aborsato.swimtrack.ui.app.weekRange
import org.junit.Assert.assertEquals
import org.junit.Test

class RoleAndWeekRoutingTest {
    @Test fun weekRangeAlwaysUsesMondayThroughSunday() {
        assertEquals("2026-11-02" to "2026-11-08", weekRange("2026-11-05"))
    }

    @Test fun weekRangeHandlesMondayWithoutMovingBackAWeek() {
        assertEquals("2026-11-02" to "2026-11-08", weekRange("2026-11-02"))
    }

    @Test fun historyRangeIncludesAllRecordsThroughTheServerDate() {
        assertEquals("1970-01-01" to "2026-11-05", historyRange("2026-11-05"))
    }
}
