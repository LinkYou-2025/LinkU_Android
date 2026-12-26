package com.linku.core.designsystem.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.theme.color.Basic
import com.linku.core.designsystem.theme.color.ThemeColorScheme
import com.linku.core.designsystem.theme.font.Laundrygothic
import com.linku.core.designsystem.theme.font.Paperlogy
import com.linku.core.designsystem.theme.font.Taebaek
import com.linku.core.designsystem.theme.font.ThemeFontScheme
import com.linku.core.designsystem.util.LocalScaffoldBackgroundReporter
import com.linku.core.designsystem.util.LocalStatusBarDarkIcons
import com.linku.core.designsystem.util.ReportScaffoldBackground
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 실제 Composition에서 공급 범위와 교체 후 상속되는 값을 검사합니다. */
@RunWith(AndroidJUnit4::class)
class ThemeProviderTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun extensionsUseLocalDefaultsWithoutAProvider() {
        lateinit var colors: ThemeColorScheme
        lateinit var font: ThemeFontScheme
        compose.setContent {
            val currentColors = MaterialTheme.linkuColors
            val currentFont = MaterialTheme.linkuFont
            SideEffect {
                colors = currentColors
                font = currentFont
            }
        }
        compose.runOnIdle {
            assertSame(Basic, colors)
            assertSame(Paperlogy, font)
        }
    }

    @Test
    fun nestedPreviewSuppliesDefaultsAndLeavingItReadsTheOuterLocals() {
        val preview = mutableStateOf(true)
        var outerColorRead = false
        lateinit var colors: ThemeColorScheme
        lateinit var font: ThemeFontScheme
        var family: FontFamily? = null
        val content: @Composable () -> Unit = {
            val currentColors = MaterialTheme.linkuColors
            val currentFont = MaterialTheme.linkuFont
            val currentFamily = MaterialTheme.typography.bodyLarge.fontFamily
            SideEffect {
                colors = currentColors
                font = currentFont
                family = currentFamily
            }
        }

        compose.setContent {
            ThemeProvider(fontScheme = Taebaek) {
                CompositionLocalProvider(
                    // 색상 구현이 Basic 하나여도 확장이 실제로 가장 가까운 Local을 읽는지 구별합니다.
                    LocalColorTheme providesComputed {
                        outerColorRead = true
                        Basic
                    },
                    // Local만 바꾸면 상위 Typography에는 Taebaek이 유지됩니다.
                    LocalFontTheme provides Laundrygothic
                ) {
                    if (preview.value) LinkuPreview(content) else content()
                }
            }
        }

        compose.runOnIdle {
            assertFalse(outerColorRead)
            assertSame(Basic, colors)
            assertSame(Paperlogy, font)
            assertEquals(Paperlogy.font, family)
            preview.value = false
        }
        compose.runOnIdle {
            assertTrue(outerColorRead)
            assertSame(Basic, colors)
            assertSame(Laundrygothic, font)
            assertEquals(Taebaek.font, family)
        }
    }

    @Test
    fun fontAndParentTypographyCanChangeIndependently() {
        val font = mutableStateOf<ThemeFontScheme>(Taebaek)
        val body = mutableStateOf(
            TextStyle(
                fontFamily = FontFamily.Serif,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                fontStyle = FontStyle.Italic,
                lineHeight = 26.sp,
                letterSpacing = 0.5.sp
            )
        )
        val colors = lightColorScheme(primary = Color.Magenta)
        val shapes = Shapes(small = CutCornerShape(7.dp))
        lateinit var appliedStyle: TextStyle
        lateinit var appliedFont: ThemeFontScheme

        compose.setContent {
            MaterialTheme(
                colorScheme = colors,
                shapes = shapes,
                typography = Typography(bodyLarge = body.value)
            ) {
                ThemeProvider(fontScheme = font.value) {
                    val scheme = MaterialTheme.linkuFont
                    val style = MaterialTheme.typography.bodyLarge
                    val inherited = LocalTextStyle.current
                    val local = LocalFontTheme.current
                    val primary = MaterialTheme.colorScheme.primary
                    val small = MaterialTheme.shapes.small
                    SideEffect {
                        assertSame(local, scheme)
                        assertEquals(style.fontFamily, inherited.fontFamily)
                        assertEquals(colors.primary, primary)
                        assertEquals(shapes.small, small)
                        appliedStyle = style
                        appliedFont = scheme
                    }
                }
            }
        }

        compose.runOnIdle {
            assertSame(Taebaek, appliedFont)
            assertEquals(body.value.copy(fontFamily = Taebaek.font), appliedStyle)
            font.value = Laundrygothic
        }
        compose.runOnIdle {
            assertSame(Laundrygothic, appliedFont)
            assertEquals(body.value.copy(fontFamily = Laundrygothic.font), appliedStyle)
            body.value = body.value.copy(fontSize = 21.sp, lineHeight = 32.sp)
        }
        compose.runOnIdle {
            assertEquals(body.value.copy(fontFamily = Laundrygothic.font), appliedStyle)
        }
    }

    @Test
    fun previewPreservesHostInputsAndScaffoldReportsWhiteOnDisposal() {
        val darkIcons = mutableStateOf(false)
        val background = mutableStateOf<Color?>(Color.Blue)
        val reports = mutableListOf<Color>()

        compose.setContent {
            CompositionLocalProvider(
                LocalStatusBarDarkIcons provides darkIcons,
                LocalScaffoldBackgroundReporter provides { reports.add(it) }
            ) {
                LinkuPreview {
                    val icons = LocalStatusBarDarkIcons.current
                    SideEffect { assertSame(darkIcons, icons) }
                    background.value?.let { ReportScaffoldBackground(it) }
                }
            }
        }

        compose.runOnIdle {
            assertEquals(listOf(Color.Blue), reports)
            background.value = Color.Red
        }
        compose.runOnIdle {
            assertEquals(listOf(Color.Blue, Color.White, Color.Red), reports)
            background.value = null
        }
        compose.runOnIdle {
            assertEquals(listOf(Color.Blue, Color.White, Color.Red, Color.White), reports)
        }
    }
}
