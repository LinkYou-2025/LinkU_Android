package com.linku.home.presentation.screen

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.domain.model.alarm.AlarmDetail
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.home.presentation.model.NoticeUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 공지의 목록 접두사와 일반 본문을 구분하고 상단 바의 뒤로가기 연결을 확인합니다. */
@RunWith(AndroidJUnit4::class)
class NoticeScreenContentTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun rendersOriginalNumberAndOnlySplitsSupportedListPrefixes() {
        val detail = AlarmDetail(
            title = "점검 안내",
            noticeDate = "2026.12.23",
            content = "본문\n* 일정\n12. 대상. 상세\n- 일반 문장",
        )
        var backCount = 0
        compose.setContent {
            ThemeProvider {
                NoticeScreenContent(
                    uiState = NoticeUiState(detail = detail),
                    onBack = { backCount++ },
                )
            }
        }

        compose.onNodeWithText(detail.title).assertIsDisplayed()
        listOf("본문", "•", "일정", "12.", "대상. 상세", "- 일반 문장").forEach {
            compose.onNodeWithText(it).assertExists()
        }
        compose.onNode(hasClickAction()).performClick()
        compose.runOnIdle { assertEquals(1, backCount) }
    }
}
