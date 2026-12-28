package com.linku.core.designsystem.mapping

import androidx.compose.ui.graphics.Color
import com.linku.core.designsystem.R
import com.linku.core.designsystem.theme.color.Basic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurationMappingTest {
    @Test
    fun `월별 숫자와 월간 카드 이미지는 1월부터 순서대로 대응한다`() {
        val numbers = listOf(
            R.drawable.ic_monthly_number_one, R.drawable.ic_monthly_number_two,
            R.drawable.ic_monthly_number_three, R.drawable.ic_monthly_number_four,
            R.drawable.ic_monthly_number_five, R.drawable.ic_monthly_number_six,
            R.drawable.ic_monthly_number_seven, R.drawable.ic_monthly_number_eight,
            R.drawable.ic_monthly_number_nine, R.drawable.ic_monthly_number_ten,
            R.drawable.ic_monthly_number_eleven, R.drawable.ic_monthly_number_twelve,
        )
        val images = listOf(
            R.drawable.img_monthly_curation_jan, R.drawable.img_monthly_curation_feb,
            R.drawable.img_monthly_curation_mar, R.drawable.img_monthly_curation_apr,
            R.drawable.img_monthly_curation_may, R.drawable.img_monthly_curation_jun,
            R.drawable.img_monthly_curation_jul, R.drawable.img_monthly_curation_aug,
            R.drawable.img_monthly_curation_sep, R.drawable.img_monthly_curation_oct,
            R.drawable.img_monthly_curation_nov, R.drawable.img_monthly_curation_dec,
        )
        assertEquals(numbers, (1..12).map(::monthNumberResOrNull))
        assertEquals(images, (1..12).map { curationCardImageResOrNull(0, it) })
    }

    @Test
    fun `범위 밖의 월은 숫자 없이 12월 배경을 쓰고 다른 페이지에는 영향을 주지 않는다`() {
        for (month in listOf(-1, 0, 13)) {
            assertNull(monthNumberResOrNull(month))
            assertEquals(R.drawable.img_monthly_curation_dec, curationCardImageResOrNull(0, month))
            assertEquals(R.drawable.img_curation_keyword, curationCardImageResOrNull(1, month))
            assertEquals(R.drawable.img_curation_remind, curationCardImageResOrNull(2, month))
            assertNull(curationCardImageResOrNull(3, month))
        }
    }

    @Test
    fun `막대는 색 미지정일 때만 순위별 파랑 단계를 적용한다`() {
        assertEquals(
            listOf(Basic.blue[300], Basic.blue[200], Basic.blue[100]),
            CurationEmotionRank.entries.map { it.barColor(Basic) },
        )
        assertEquals(Color.Transparent, CurationEmotionRank.FIRST.barColor(Basic, Color.Transparent))
        assertEquals(Basic.blue[30], CurationEmotionRank.SECOND.barColor(Basic, Basic.blue[30]))
    }
}
