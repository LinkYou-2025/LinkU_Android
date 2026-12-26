package com.linku.core.designsystem.alarm

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.theme.ThemeProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 최초 안내와 설정 화면이 각각 정책을 적용할 수 있도록 두 콜백을 구분합니다. */
@RunWith(AndroidJUnit4::class)
class AlarmUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun confirmationDoesNotAlsoSendDismissRequest() {
        val events = mutableListOf<String>()
        compose.setContent {
            ThemeProvider {
                AlarmAllowDialog(
                    onDismissRequest = { events.add("닫기") },
                    onConfirmation = { events.add("허용") },
                )
            }
        }
        compose.onNodeWithText("허용하기").performClick()
        compose.runOnIdle { assertEquals(listOf("허용"), events) }
        compose.onNodeWithText("나중에").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(listOf("허용", "닫기"), events) }
    }

    @Test
    fun alarmButtonOpensWithOrWithoutBadge() {
        val hasNotice = mutableStateOf(false)
        var clicks = 0
        compose.setContent {
            ThemeProvider {
                AlarmButton(
                    isNoticeExist = hasNotice.value,
                    onClick = { clicks++ },
                    modifier = Modifier.testTag("alarm"),
                )
            }
        }

        compose.onNodeWithTag("alarm").performClick()
        compose.runOnIdle { hasNotice.value = true }
        compose.onNodeWithTag("alarm").performClick()
        compose.runOnIdle { assertEquals(2, clicks) }
    }
}
