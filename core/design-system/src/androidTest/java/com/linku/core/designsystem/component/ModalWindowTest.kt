package com.linku.core.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.theme.ThemeProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 버튼 처리 중에는 모달의 대상이 유효하고, 처리 직후에만 닫기 요청이 전달되어야 합니다. */
@RunWith(AndroidJUnit4::class)
class ModalWindowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun singleButtonConfirmsBeforeClosingAndVisibilityBelongsToCaller() {
        val events = mutableListOf<String>()
        val visible = mutableStateOf(false)
        compose.setContent {
            ThemeProvider {
                ModalWindow(
                    visible = visible.value,
                    onOkay = { events.add("확인") },
                    onDismiss = {
                        events.add("닫기")
                        visible.value = false
                    },
                    positiveText = "확인",
                    title = "안내",
                ) { Text("본문") }
            }
        }

        compose.onNodeWithText("안내").assertDoesNotExist()
        compose.runOnIdle { visible.value = true }
        compose.onNodeWithText("본문").assertIsDisplayed()
        compose.onNodeWithText("확인").performClick()
        compose.onNodeWithText("안내").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("확인", "닫기"), events) }
    }

    @Test
    fun twoButtonsDispatchOnlyTheirOwnActionThenDismiss() {
        val events = mutableListOf<String>()
        val handleCancel = mutableStateOf(true)
        compose.setContent {
            ThemeProvider {
                ModalWindow(
                    visible = true,
                    onOkay = { events.add("확인") },
                    onNegativeClick = if (handleCancel.value) {
                        { events.add("취소") }
                    } else null,
                    onDismiss = { events.add("닫기") },
                    positiveText = "확인",
                    negativeText = "취소",
                    title = "안내",
                    showLogo = false,
                ) { Text("본문") }
            }
        }

        compose.onNodeWithText("취소").performClick()
        compose.onNodeWithText("확인").performClick()
        compose.runOnIdle { handleCancel.value = false }
        compose.onNodeWithText("취소").performClick()
        compose.runOnIdle {
            assertEquals(listOf("취소", "닫기", "확인", "닫기", "닫기"), events)
        }
    }
}
