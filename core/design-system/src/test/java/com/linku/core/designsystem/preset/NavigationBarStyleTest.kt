package com.linku.core.designsystem.preset

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.R
import com.linku.core.designsystem.theme.color.Basic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/** 원본 좌표와 표시 dp를 혼동하거나 큐레이션의 보정을 빠뜨리는 회귀를 검사합니다. */
class NavigationBarStyleTest {
    @Test
    fun iconSizesFollowSourceRatioAndIndividualMagnification() {
        fun assertIcon(icon: NavigationIcon, id: Int, source: Size, scale: Float, width: Float, height: Float) {
            assertEquals(id, icon.icon)
            assertEquals(source, icon.size)
            assertEquals(scale, icon.magnification, 0f)
            val displayed = NavigationBarStyle.displaySize(icon.size, icon.magnification)
            assertEquals(width, displayed.width.value, 0.0001f)
            assertEquals(height, displayed.height.value, 0.0001f)
        }

        with(NavigationBarStyle) {
            assertIcon(home, R.drawable.ic_home_login_shell_navigation, Size(26f, 26f), 1.2f, 28.8f, 28.8f)
            assertIcon(file, R.drawable.ic_file, Size(27.85f, 26f), 1.2f, 30.84923f, 28.8f)
            assertIcon(curation, R.drawable.ic_curation, Size(31f, 13.78f), 0.75f, 40.49347f, 18f)
            assertIcon(myPage, R.drawable.ic_mypage, Size(27.83f, 27.83f), 1.2f, 28.8f, 28.8f)
            assertEquals(14.dp, topPadding(false))
            assertEquals(0.dp, iconOffsetY(false))
            assertEquals(20.dp, topPadding(true))
            assertEquals((-2).dp, iconOffsetY(true))
        }
    }

    @Test
    fun selectionChangesForegroundWithoutLosingTheSuppliedFont() {
        val selected = NavigationBarStyle.label(true, Basic, FontFamily.Serif)
        val other = NavigationBarStyle.label(false, Basic, FontFamily.Monospace)
        assertSame(Basic.maincolor, selected.brush)
        assertEquals(FontFamily.Serif, selected.fontFamily)
        assertNull(other.brush)
        assertEquals(Color(0xFFCACACA), other.color)
        assertEquals(FontFamily.Monospace, other.fontFamily)
        for (style in listOf(selected, other)) {
            assertEquals(12.sp, style.fontSize)
            assertEquals(14.sp, style.lineHeight)
            assertEquals(FontWeight.Normal, style.fontWeight)
        }
    }
}
