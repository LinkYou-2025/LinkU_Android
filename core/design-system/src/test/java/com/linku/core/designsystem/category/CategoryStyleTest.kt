package com.linku.core.designsystem.category

import androidx.compose.ui.graphics.Color
import com.linku.core.domain.model.category.CategoryType
import com.linku.core.designsystem.theme.color.CategoryColorStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class CategoryStyleTest {

    @Test
    fun `고정 카테고리와 색상 선택기의 열여섯 대표색은 선언 순서가 같다`() {
        val styles = CategoryColorStyle.categoryStyleList
        assertEquals(16, styles.size)
        assertEquals(styles.size, CategoryType.entries.size)
        for ((index, category) in CategoryType.entries.withIndex()) {
            assertSame(styles[index], category.fixedColorStyle)
            val rgb = category.colorCode.removePrefix("#").toLong(16)
            assertEquals(Color(0xFF000000L or rgb), styles[index].color4)
        }
    }
}
