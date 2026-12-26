package com.linku.core.designsystem.component

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.modifier.ImageShadowStyle
import com.linku.core.designsystem.theme.color.Basic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** 화면을 띄우지 않고 선택·활성 조건에 따른 표현과 그림자 여백 계산을 검사합니다. */
class ComponentStyleTest {
    @Test
    fun uncheckedIndicatorsKeepDistinctMarksAndBorders() {
        val filled = CheckIndicatorStyle.Filled
        val outlined = CheckIndicatorStyle.Outlined

        assertTrue(filled.showsMark(false))
        assertEquals(Basic.gray[300], filled.containerColor(false, Basic))
        assertNull(filled.border(false, Basic))

        assertFalse(outlined.showsMark(false))
        assertEquals(Basic.white, outlined.containerColor(false, Basic))
        val border = requireNotNull(outlined.border(false, Basic))
        assertEquals(1.dp, border.width)
        assertEquals(SolidColor(Basic.gray[200]), border.brush)

        for (style in CheckIndicatorStyle.entries) {
            assertTrue(style.showsMark(true))
            assertEquals(Basic.purple[200], style.containerColor(true, Basic))
            assertNull(style.border(true, Basic))
        }
    }

    @Test
    fun buttonUsesTheSuppliedActiveOrInactiveBrush() {
        assertSame(Basic.maincolor, GradientButtonStyle.brush(true, Basic))
        assertSame(Basic.inactiveColor, GradientButtonStyle.brush(false, Basic))
    }

    @Test
    fun shadowPaddingUsesTheLargestAbsoluteOffsetAndThreeBlurRadii() {
        assertEquals(34, ImageShadowStyle.paddingDp(0, -4, 10))
        assertEquals(19, ImageShadowStyle.paddingDp(-10, 6, 3))
        assertEquals(19, ImageShadowStyle.paddingDp(6, 10, 3))
    }
}
