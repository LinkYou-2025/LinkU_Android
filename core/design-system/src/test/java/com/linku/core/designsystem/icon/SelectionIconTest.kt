package com.linku.core.designsystem.icon

import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.designsystem.R
import org.junit.Assert.assertEquals
import org.junit.Test

class SelectionIconTest {

    @Test
    fun `모든 관심사에 기존 관심사 아이콘을 대응시킨다`() {
        val expected = mapOf(
            Interest.BUSINESS to R.drawable.ic_interest_business,
            Interest.STARTUP to R.drawable.ic_interest_startup,
            Interest.INSIGHTS to R.drawable.ic_interest_insights,
            Interest.DESIGN to R.drawable.ic_interest_design,
            Interest.CURRENT_EVENTS to R.drawable.ic_interest_current_events,
            Interest.STUDY to R.drawable.ic_interest_study,
            Interest.IT to R.drawable.ic_interest_it,
            Interest.CAREER to R.drawable.ic_interest_career,
            Interest.COLLECT to R.drawable.ic_interest_collect,
            Interest.SOCIETY to R.drawable.ic_interest_society,
            Interest.WRITING to R.drawable.ic_interest_writing,
            Interest.PSYCHOLOGY to R.drawable.ic_interest_psychology,
        )

        assertEquals(expected, Interest.entries.associateWith { it.iconResId })
    }

    @Test
    fun `모든 저장 목적에 기존 목적 아이콘을 대응시킨다`() {
        val expected = mapOf(
            Purpose.CAREER to R.drawable.ic_purpose_career,
            Purpose.CREATION_REFERENCE to R.drawable.ic_purpose_creation_reference,
            Purpose.INSIGHTS to R.drawable.ic_purpose_insights,
            Purpose.SIDE_PROJECT to R.drawable.ic_purpose_side_project,
            Purpose.STUDY to R.drawable.ic_purpose_study,
            Purpose.LATER_READING to R.drawable.ic_purpose_later_reading,
            Purpose.SELF_DEVELOPMENT to R.drawable.ic_purpose_self_development,
            Purpose.WORK to R.drawable.ic_purpose_work,
            Purpose.OTHERS to R.drawable.ic_purpose_others,
        )

        assertEquals(expected, Purpose.entries.associateWith { it.iconResId })
    }
}
