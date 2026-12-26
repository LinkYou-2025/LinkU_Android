package com.linku.curation.presentation.ui.chip

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.preset.KeywordChipLevel
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.util.LocalFigmaDimens
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 배율과 단계 변경이 실제 칩에 적용되고 역순으로 그려도 원래 슬롯으로 클릭되는지 확인합니다. */
@RunWith(AndroidJUnit4::class)
class KeywordChipTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun shortKeywordFollowsMinimumHeightAfterScaleAndLevelChanges() {
        val scale = mutableStateOf(1f)
        val level = mutableStateOf(KeywordChipLevel.HIGH)
        compose.setContent {
            ThemeProvider {
                val factor = scale.value
                CompositionLocalProvider(LocalFigmaDimens provides { value: Float -> (value * factor).dp }) {
                    KeywordChip(Modifier.testTag("chip"), level.value, "#한")
                }
            }
        }

        val chip = compose.onNodeWithTag("chip")
        chip.assertHeightIsEqualTo(54.dp)
        compose.runOnIdle { scale.value = 1.5f }
        chip.assertHeightIsEqualTo(81.dp)
        compose.runOnIdle { level.value = KeywordChipLevel.LOW }
        chip.assertHeightIsEqualTo(63.dp)
    }

    @Test
    fun cloudKeepsNineSlotsAndForwardsUpdatedRawKeywords() {
        val keywords = mutableStateOf((1..10).map { "단어$it" })
        val clicks = mutableListOf<Pair<Int, String>>()
        compose.setContent {
            ThemeProvider {
                CurationKeywordCloud(keywords = keywords.value) { index, keyword ->
                    clicks.add(index to keyword)
                }
            }
        }

        compose.onNodeWithText("단어10").assertDoesNotExist()
        compose.onNodeWithText("단어9").performClick()
        compose.onNodeWithText("단어1").performClick()
        compose.runOnIdle { keywords.value = listOf("변경") }
        compose.onNodeWithText("변경").performClick()
        compose.runOnIdle {
            assertEquals(listOf(8 to "단어9", 0 to "단어1", 0 to "변경"), clicks)
        }
    }
}
