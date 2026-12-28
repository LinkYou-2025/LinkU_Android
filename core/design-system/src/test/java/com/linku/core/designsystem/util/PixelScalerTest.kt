package com.linku.core.designsystem.util

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

/** 시안의 각 축과 호출부가 실제로 할당받은 영역을 대응시킵니다. */
class PixelScalerTest {

    @Test
    fun widthAndHeightCanEachLimitTheSameDesign() {
        val narrow = PixelScaler(75.dp, 120.dp, baseWidth = 100.dp, baseHeight = 80.dp)
        val short = PixelScaler(120.dp, 40.dp, baseWidth = 100.dp, baseHeight = 80.dp)

        with(narrow) {
            assertEquals(0.75f, scale, 0f)
            assertEquals(10.5.dp, 14.dp.scaled())
            assertEquals(12.sp, 16.sp.scaled())
        }
        with(short) {
            assertEquals(0.5f, scale, 0f)
            assertEquals(6.75.dp, 13.5.dp.scaled())
            assertEquals(7.5.sp, 15.sp.scaled())
        }
    }

    @Test
    fun smallerDesignCanScaleUpInTheSameParent() {
        val original = PixelScaler(60.dp, 90.dp, baseWidth = 60.dp, baseHeight = 72.dp)
        val scaler = PixelScaler(60.dp, 90.dp, baseWidth = 30.dp, baseHeight = 36.dp)
        assertEquals(1f, original.scale, 0f)
        with(scaler) {
            assertEquals(2f, scale, 0f)
            assertEquals(5.dp, 2.5.dp.scaled())
        }
    }
}
