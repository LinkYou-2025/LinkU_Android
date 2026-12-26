package com.linku.feature.component

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.design.component.CheckIndicatorStyle
import com.linku.design.theme.ThemeProvider
import com.linku.design.theme.font.Paperlogy
import com.linku.design.theme.font.Taebaek
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 본체의 일반 UI가 호출부의 테마와 활성 상태를 따르는지 확인합니다. */
@RunWith(AndroidJUnit4::class)
class CommonUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun brushTextUsesNearestFontUnlessExplicitlyOverridden() {
        val brush = Brush.horizontalGradient(listOf(Color.Blue, Color.Red))
        compose.setContent {
            ThemeProvider(fontScheme = Taebaek) {
                Column {
                    ThemeProvider { BrushText("중첩", brush = brush) }
                    BrushText("외부", brush = brush)
                    BrushText("지정", brush = brush, fontFamily = FontFamily.Default)
                }
            }
        }

        fun style(text: String) = compose.onNodeWithText(text).fetchSemanticsNode()
            .config[SemanticsProperties.Text].single().spanStyles.single().item

        assertEquals(Paperlogy.font, style("중첩").fontFamily)
        assertEquals(Taebaek.font, style("외부").fontFamily)
        assertEquals(FontFamily.Default, style("지정").fontFamily)
        assertEquals(brush, style("지정").brush)
    }

    @Test
    fun bottomButtonUsesEnabledStateAndIndicatorsLeaveClicksToParent() {
        val enabled = mutableStateOf(false)
        var clicks = 0
        compose.setContent {
            ThemeProvider {
                Column {
                    CheckIndicator(enabled.value, Modifier.testTag("filled"))
                    CheckIndicator(
                        checked = enabled.value,
                        modifier = Modifier.testTag("outlined"),
                        style = CheckIndicatorStyle.Outlined,
                    )
                    BottomGradientButton(
                        text = "다음",
                        enabled = enabled.value,
                        onClick = { clicks++ },
                    )
                }
            }
        }

        compose.onNodeWithTag("filled").assertWidthIsEqualTo(18.dp).assertHasNoClickAction()
        compose.onNodeWithTag("outlined").assertWidthIsEqualTo(20.dp).assertHasNoClickAction()
        compose.onNodeWithText("다음").assertIsNotEnabled().performTouchInput { click() }
        compose.runOnIdle {
            assertEquals(0, clicks)
            enabled.value = true
        }
        compose.onNodeWithText("다음").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1, clicks) }
    }
}
