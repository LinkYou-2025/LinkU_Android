package com.linku.core.designsystem.component

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.theme.ThemeProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 실제 시간 대기 없이 종료 요청과 호출 화면이 제어하는 표시 상태를 구분합니다. */
@RunWith(AndroidJUnit4::class)
class TimedCustomToastMessageTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun requestsDismissOnceAtThreeSecondsAndWaitsForCallerToHide() {
        val visible = mutableStateOf(true)
        var dismissals = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            ThemeProvider {
                TimedCustomToastMessage(visible.value, "저장 완료", { dismissals++ })
            }
        }

        compose.mainClock.advanceTimeBy(2_999, ignoreFrameDuration = true)
        compose.runOnIdle { assertEquals(0, dismissals) }
        compose.mainClock.advanceTimeBy(1, ignoreFrameDuration = true)
        compose.runOnIdle { assertEquals(1, dismissals) }
        compose.mainClock.advanceTimeBy(3_100)
        compose.onNodeWithText("저장 완료").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(1, dismissals)
            visible.value = false
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("저장 완료").assertDoesNotExist()
    }

    @Test
    fun replacingMessageRestartsDelayAndHidingCancelsPendingDismiss() {
        val message = mutableStateOf("첫 번째")
        val visible = mutableStateOf(true)
        val dismissed = mutableListOf<String>()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            ThemeProvider {
                val text = message.value
                TimedCustomToastMessage(visible.value, text, { dismissed.add(text) })
            }
        }

        compose.mainClock.advanceTimeBy(2_000)
        compose.runOnIdle { message.value = "두 번째" }
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("두 번째").assertIsDisplayed()
        compose.runOnIdle { assertEquals(emptyList<String>(), dismissed) }
        compose.mainClock.advanceTimeBy(1_200)
        compose.runOnIdle {
            assertEquals(listOf("두 번째"), dismissed)
            message.value = "세 번째"
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.runOnIdle { visible.value = false }
        compose.mainClock.advanceTimeBy(3_100)
        compose.runOnIdle { assertEquals(listOf("두 번째"), dismissed) }
    }
}
