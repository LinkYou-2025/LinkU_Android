package com.linku.link.presentation.viewmodel

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 새로 고른 상황이 사용자의 지금 직업에 속할 때만 수정을 허용하는지 검증합니다. */
class LinkSituationUpdateValidationTest {

    @Test
    fun `상황을 바꾸지 않으면 직업을 몰라도 허용한다`() {
        assertTrue(isLinkSituationUpdateAllowed(situationIdToUpdate = null, jobId = null))
        assertTrue(isLinkSituationUpdateAllowed(situationIdToUpdate = null, jobId = 2L))
    }

    @Test
    fun `지금 직업에 속한 상황만 허용한다`() {
        // 직업 2의 상황 ID는 9부터 16까지
        assertTrue(isLinkSituationUpdateAllowed(situationIdToUpdate = 9L, jobId = 2L))
        assertTrue(isLinkSituationUpdateAllowed(situationIdToUpdate = 16L, jobId = 2L))
        assertFalse(isLinkSituationUpdateAllowed(situationIdToUpdate = 8L, jobId = 2L))
        assertFalse(isLinkSituationUpdateAllowed(situationIdToUpdate = 17L, jobId = 2L))
    }

    @Test
    fun `직업을 확인하지 못했거나 모르는 직업이면 허용하지 않는다`() {
        assertFalse(isLinkSituationUpdateAllowed(situationIdToUpdate = 10L, jobId = null))
        assertFalse(isLinkSituationUpdateAllowed(situationIdToUpdate = 10L, jobId = 7L))
    }
}
