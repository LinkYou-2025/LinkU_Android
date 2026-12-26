package com.linku.core.designsystem.preset

import android.content.res.Configuration
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.color.Basic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 상위 텍스트와 창 너비를 독립적으로 바꿔 스타일을 처음 값에 고정하는 회귀를 감지합니다. */
@RunWith(AndroidJUnit4::class)
class KeywordChipStyleTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun levelsInheritTextAndRecalculateOnlyScaledDimensions() {
        val parent = mutableStateOf(
            TextStyle(
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                letterSpacing = 1.sp,
                fontSize = 30.sp,
            )
        )
        val width = mutableStateOf(412)
        val density = mutableStateOf(2f)
        lateinit var high: KeywordChipStyle
        lateinit var middle: KeywordChipStyle
        lateinit var low: KeywordChipStyle

        compose.setContent {
            val configuration = Configuration(LocalConfiguration.current).apply {
                screenWidthDp = width.value
                screenHeightDp = 1834
            }
            CompositionLocalProvider(
                LocalConfiguration provides configuration,
                LocalDensity provides Density(density.value, fontScale = 1.5f),
            ) {
                ThemeProvider {
                    CompositionLocalProvider(LocalTextStyle provides parent.value) {
                        val first = KeywordChipLevel.HIGH.toKeywordChipStyle()
                        val second = KeywordChipLevel.MIDDLE.toKeywordChipStyle()
                        val third = KeywordChipLevel.LOW.toKeywordChipStyle()
                        SideEffect {
                            high = first
                            middle = second
                            low = third
                        }
                    }
                }
            }
        }

        fun checkStyles(scale: Int) {
            assertEquals((24 * scale).dp, high.horizontalPadding)
            assertEquals((22 * scale).dp, middle.horizontalPadding)
            assertEquals((20 * scale).dp, low.horizontalPadding)
            assertEquals((54 * scale).dp, high.minHeight)
            assertEquals(high.minHeight, middle.minHeight)
            assertEquals((42 * scale).dp, low.minHeight)
            assertEquals((20 * scale).dp, high.cornerRadius)
            assertEquals(high.cornerRadius, middle.cornerRadius)
            assertEquals((18 * scale).dp, low.cornerRadius)

            val shadow = requireNotNull(high.shadow)
            assertEquals((20 * scale).dp, shadow.elevation)
            assertEquals(Basic.curationKeywordChipShadowColor, shadow.spotColor)
            assertEquals(shadow.spotColor, shadow.ambientColor)
            assertTrue(shadow.clip)
            assertNull(middle.shadow)
            assertNull(low.shadow)
            assertEquals(1f, high.alpha, 0f)
            assertEquals(0.9f, middle.alpha, 0f)
            assertEquals(0.65f, low.alpha, 0f)

            val expected = parent.value.copy(
                fontSize = 20.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Medium,
                color = Basic.curationKeywordChipTextColor,
                textAlign = TextAlign.Center,
            )
            assertEquals(expected.copy(fontWeight = FontWeight.SemiBold), high.textStyle)
            assertEquals(expected, middle.textStyle)
            assertEquals(expected.copy(fontSize = 16.sp, color = Basic.curationKeywordChipTextColorLow), low.textStyle)
        }

        compose.runOnIdle {
            checkStyles(1)
            parent.value = parent.value.copy(fontFamily = FontFamily.Monospace, letterSpacing = 3.sp)
        }
        compose.runOnIdle {
            checkStyles(1)
            width.value = 618
        }
        compose.runOnIdle {
            assertEquals(36.dp, high.horizontalPadding)
            assertEquals(81.dp, middle.minHeight)
            assertEquals(27.dp, low.cornerRadius)
            width.value = 824
        }
        compose.runOnIdle {
            checkStyles(2)
            density.value = 3f
        }
        compose.runOnIdle { checkStyles(2) }
    }
}
