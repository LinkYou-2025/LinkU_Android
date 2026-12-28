package com.linku.core.designsystem

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.linku.core.designsystem.theme.color.Basic
import org.junit.Assert.assertEquals
import org.junit.Test

/** 팔레트의 기준값과 과거 API, 실제로 소비되는 브러시의 구성을 비교합니다. */
class ThemeColorSchemeTest {

    @Test
    fun paletteKeepsBothBlueStepsAndReturnsUnspecifiedForMissingKeys() {
        assertEquals(Color(0xFFE5EDFF), Basic.blue[20])
        assertEquals(Color(0xFFC7D9FF), Basic.blue[30])
        assertEquals(Color(0xFFE5EDFF), Basic.blue[50])
        assertEquals(Color(0xFF95B6FF), Basic.blue[100])
        assertEquals(Color(0xFF2C6FFF), Basic.blue[200])
        assertEquals(Color(0xFF1451D5), Basic.blue[300])
        assertEquals(Color(0xFFFBEFFF), Basic.purple[50])
        assertEquals(Color(0xFFE5ACF4), Basic.purple[100])
        assertEquals(Color(0xFFCB59EB), Basic.purple[200])
        assertEquals(Color(0xFF9A3AB5), Basic.purple[300])
        assertEquals(Color.Unspecified, Basic.blue[40])
        assertEquals(Color.Unspecified, Basic.purple[20])
        assertEquals(Color.Unspecified, Basic.gray[900])
    }

    @Suppress("DEPRECATION")
    @Test
    fun legacyColorsMatchDefaultStepsExceptForPurple50() {
        assertEquals(Color(0xFFFBEEFF), Color.Purple50)
        assertEquals(
            listOf(Color.Blue50, Color.Blue100, Color.Blue200, Color.Blue300),
            listOf(50, 100, 200, 300).map { Basic.blue[it] }
        )
        assertEquals(
            listOf(Color.Purple100, Color.Purple200, Color.Purple300),
            listOf(100, 200, 300).map { Basic.purple[it] }
        )
        val gray = listOf(
            Color.Gray100, Color.Gray200, Color.Gray300, Color.Gray400,
            Color.Gray500, Color.Gray600, Color.Gray700, Color.Gray800
        )
        assertEquals(gray, (1..8).map { Basic.gray[it * 100] })
        assertEquals(
            listOf(
                Color(0xFFF5F6F9), Color(0xFFE9EAEE), Color(0xFFD7D9DF), Color(0xFFB7B9BF),
                Color(0xFFA1A3A9), Color(0xFF87898F), Color(0xFF5F6167), Color(0xFF43454B)
            ),
            gray
        )
        assertEquals(Color(0xFF35DF79), Color.Positive)
        assertEquals(Color(0xFFFF5E5E), Color.Negative)
        assertEquals(Color.Positive, Basic.positive)
        assertEquals(Color.Negative, Basic.negative)
        assertEquals(SolidColor(Basic.gray[300]), Basic.inactiveColor)
    }

    @Test
    fun mainBrushesKeepTheirDirectionEndpointsAndOpacity() {
        val blue = Color(0xFF2C6FFF)
        val accent = Color(0xFFC800FF)
        val purple = Color(0xFFCB59EB)
        assertEquals(accent, Basic.accentColor)
        assertEquals(Brush.horizontalGradient(listOf(blue, accent)), Basic.maincolor)
        assertEquals(Brush.verticalGradient(listOf(blue, accent)), Basic.verticalMainColor)
        assertEquals(
            Brush.linearGradient(listOf(accent, blue), start = Offset.Zero, end = Offset.Infinite),
            Basic.linearMainColor
        )
        assertEquals(
            Brush.horizontalGradient(listOf(blue.copy(alpha = 0.1f), purple.copy(alpha = 0.1f))),
            Basic.backgroundmaincolor
        )
        assertEquals(
            Brush.horizontalGradient(listOf(blue.copy(alpha = 0.1f), accent.copy(alpha = 0.1f))),
            Basic.selectedChipGradient
        )
        assertEquals(
            Brush.horizontalGradient(listOf(blue.copy(alpha = 0.06f), accent.copy(alpha = 0.06f))),
            Basic.backgroundGradient6
        )
    }

    @Test
    fun curationBrushesKeepDistinctBluesAndCardStops() {
        val black = Color(0xFF000208)
        assertEquals(black, Basic.black)
        assertEquals(Brush.horizontalGradient(listOf(Color(0xFF1451D5), black)), Basic.curationGradient)
        assertEquals(Brush.horizontalGradient(listOf(Color(0xFF2C6FFF), black)), Basic.emotionTitleGradient)
        val white = Color.White.copy(alpha = 0.4f)
        assertEquals(
            Brush.verticalGradient(0f to white, 0.6f to white, 1f to Color(0xFFE5EDFF)),
            Basic.curationFirstCardBackground
        )
        assertEquals(
            Brush.verticalGradient(0f to Color.Transparent, 1f to Color(0x66000000)),
            Basic.curationCardOverlayGradient
        )
    }
}
