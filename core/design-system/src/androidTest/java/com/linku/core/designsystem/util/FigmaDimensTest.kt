package com.linku.core.designsystem.util

import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.theme.ThemeProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 기기의 실제 설정을 바꾸지 않고 Composition에 전달하는 화면 크기와 밀도만 바꿉니다. */
@RunWith(AndroidJUnit4::class)
class FigmaDimensTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun uniformAndSeparateScalesRespondToEachAxisAndKeepDensityIndependent() {
        val size = mutableStateOf(824 to 1834)
        val density = mutableStateOf(Density(density = 2f, fontScale = 1.5f))
        lateinit var uniform: (Float) -> Dp
        lateinit var axes: Pair<(Float) -> Dp, (Float) -> Dp>
        lateinit var providedDensity: Density
        var scaledInt = Dp.Unspecified
        var scaledFloat = Dp.Unspecified

        compose.setContent {
            val configuration = Configuration(LocalConfiguration.current).apply {
                screenWidthDp = size.value.first
                screenHeightDp = size.value.second
            }
            val fallback = 10.scaler
            SideEffect { assertEquals(10.dp, fallback) }
            CompositionLocalProvider(
                LocalConfiguration provides configuration,
                LocalDensity provides density.value
            ) {
                ThemeProvider {
                    val shared = LocalFigmaDimens.current
                    val separate = rememberFigmaDimensSeparate()
                    val currentDensity = LocalDensity.current
                    val integer = 10.scaler
                    val decimal = 2.5f.scaler
                    SideEffect {
                        uniform = shared
                        axes = separate
                        providedDensity = currentDensity
                        scaledInt = integer
                        scaledFloat = decimal
                    }
                }
            }
        }

        fun assertSize(scale: Float, width: Int, height: Int) {
            assertEquals((10f * scale).dp, scaledInt)
            assertEquals((2.5f * scale).dp, scaledFloat)
            assertEquals(width.toFloat(), axes.first(412f).value, 0.001f)
            assertEquals(height.toFloat(), axes.second(917f).value, 0.001f)
        }

        compose.runOnIdle {
            assertSize(2f, 824, 1834)
            assertEquals(2f, providedDensity.density, 0f)
            assertEquals(1f, providedDensity.fontScale, 0f)
            size.value = 618 to 1834
        }
        compose.runOnIdle {
            assertSize(1.5f, 618, 1834)
            size.value = 618 to 917
        }
        compose.runOnIdle {
            assertSize(1f, 618, 917)
            size.value = 917 to 618
        }
        val beforeDensityChange = compose.runOnIdle {
            assertSize(1f, 917, 618)
            density.value = Density(density = 3f, fontScale = 2f)
            uniform
        }
        compose.runOnIdle {
            assertSame(beforeDensityChange, uniform)
            assertSize(1f, 917, 618)
            assertEquals(3f, providedDensity.density, 0f)
            assertEquals(1f, providedDensity.fontScale, 0f)
        }
    }
}
