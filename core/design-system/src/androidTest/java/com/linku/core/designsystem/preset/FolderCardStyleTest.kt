package com.linku.core.designsystem.preset

import android.graphics.Region
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** 실제 그리기 크기로 만든 경로에서 폴더의 탭과 안쪽 영역을 확인합니다. */
@RunWith(AndroidJUnit4::class)
class FolderCardStyleTest {
    @Test
    fun maskFitsBothAxesEvenWhenTheCardIsWideOrTall() {
        fun checkOutline(width: Int, height: Int) {
            val outline = FolderMaskShape.createOutline(
                Size(width.toFloat(), height.toFloat()),
                LayoutDirection.Ltr,
                Density(2f),
            ) as Outline.Generic
            val path = outline.path
            val bounds = path.getBounds()
            assertEquals(width.toFloat(), bounds.right, 0.001f)
            assertEquals(height.toFloat(), bounds.bottom, 0.001f)
            assertEquals(0.77f * height / 116f, bounds.top, 0.001f)

            val area = Region()
            area.setPath(path.asAndroidPath(), Region(0, 0, width, height))
            // 왼쪽 탭만 윗줄에 닿고 아래에서는 전면 전체가 이어져야 합니다.
            assertTrue(area.contains(width / 5, height / 20))
            assertFalse(area.contains(width * 2 / 3, height / 20))
            assertTrue(area.contains(width * 2 / 3, height / 2))
        }
        checkOutline(348, 58)
        checkOutline(87, 232)
    }

    @Test
    fun cardAndSkeletonUseTheirOwnConstraintsButKeepTheSameMaskHeight() {
        with(FolderCardStyle) {
            assertEquals(DpSize(165.3.dp, 145.8535.dp), size)
            assertEquals(DpSize(174.dp, 154.041.dp), skeletonSize)
            assertEquals(116.dp, maskHeight)
            assertEquals(0.5f, scale(size.width / 2, size.height, size), 0.001f)
            assertEquals(0.5f, scale(skeletonSize.width, skeletonSize.height / 2, skeletonSize), 0.001f)
            assertEquals(4.dp, paperShadow(0.5f).elevation)
            assertEquals(4.dp, blurRadius)
            assertNull(backdropBlur(0f))
        }
    }
}
