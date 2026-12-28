package com.linku.core.designsystem.category

import androidx.compose.ui.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.domain.model.category.CategoryColorList
import com.linku.core.designsystem.theme.color.CategoryColorStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** 실제 Android 색상 파서를 거쳐 서버 응답의 변환과 실패 전파를 확인합니다. */
@RunWith(AndroidJUnit4::class)
class CategoryColorStyleMapTest {

    private val category = CategoryColorList(
        categoryId = 42L,
        categoryName = "기술",
        colorName = "파랑",
        colorCode1 = "#123456",
        colorCode2 = "#2468AC",
        colorCode3 = "#80ABCDEF",
        colorCode4 = "#DEF012",
    )

    @Test
    fun 서버_색상_네_단계를_역순으로_대응시키고_알파를_유지한다() {
        val styles = listOf(category).toCategoryColorStyleMap()

        assertEquals(
            CategoryColorStyle(
                color1 = Color(0xFFDEF012),
                color2 = Color(0x80ABCDEF),
                color3 = Color(0xFF2468AC),
                color4 = Color(0xFF123456),
            ),
            styles.getValue("기술"),
        )
    }

    @Test
    fun 이름을_그대로_쓰고_중복된_이름은_첫_위치에_마지막_스타일을_남긴다() {
        val other = category.copy(categoryId = 3L, categoryName = " 기술 ")
        val last = category.copy(categoryId = 7L, colorCode4 = "#112233")

        val styles = listOf(category, other, last).toCategoryColorStyleMap()

        assertEquals(listOf("기술", " 기술 "), styles.keys.toList())
        assertEquals(Color(0xFF112233), styles.getValue("기술").color1)
        assertEquals(Color(0xFFDEF012), styles.getValue(" 기술 ").color1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun 뒤에서_같은_이름이_덮어써도_앞선_색상_변환_오류를_전파한다() {
        val invalid = category.copy(colorCode2 = "#12")

        listOf(invalid, category).toCategoryColorStyleMap()
    }

    @Test
    fun 빈_목록에는_기본_스타일을_추가하지_않는다() {
        assertTrue(emptyList<CategoryColorList>().toCategoryColorStyleMap().isEmpty())
    }
}
