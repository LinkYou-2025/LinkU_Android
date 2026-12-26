package com.linku.core.designsystem.theme.font

import android.graphics.Paint
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.linku.core.designsystem.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** 폰트 파일과 굵기의 대응 및 Material 스타일별 상속을 검사합니다. */
@RunWith(AndroidJUnit4::class)
class FontSchemeTest {

    @Test
    fun fontFamiliesKeepTheirResourceWeightsAndOrder() {
        assertEquals(
            FontFamily(
                Font(R.font.paperlogy_black, FontWeight.Black),
                Font(R.font.paperlogy_bold, FontWeight.Bold),
                Font(R.font.paperlogy_extra_bold, FontWeight.ExtraBold),
                Font(R.font.paperlogy_light, FontWeight.Light),
                Font(R.font.paperlogy_medium, FontWeight.Medium),
                Font(R.font.paperlogy_regular, FontWeight.Normal),
                Font(R.font.paperlogy_semi_bold, FontWeight.SemiBold),
                Font(R.font.paperlogy_thin, FontWeight.Thin),
                Font(R.font.paperlogy_extra_light, FontWeight.ExtraLight)
            ),
            Paperlogy.font
        )
        assertEquals(
            FontFamily(
                Font(R.font.laundrygothic_bold, FontWeight.Bold),
                Font(R.font.laundrygothic_regular, FontWeight.Normal)
            ),
            Laundrygothic.font
        )
        assertEquals(FontFamily(Font(R.font.taebaek_font, FontWeight.Normal)), Taebaek.font)
    }

    /** 두 버전에서 한글 폭은 같고 달러 기호의 전진 폭은 615에서 555로 줄었습니다. */
    @Test
    fun paperlogyVersionsKeepDistinctRegularMetrics() {
        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        val paint = Paint(Paint.LINEAR_TEXT_FLAG).apply { textSize = 90f }

        paint.typeface = resources.getFont(R.font.paperlogy_4regular)
        val previousHangul = paint.measureText("링큐")
        val previousDollar = paint.measureText("\$")

        paint.typeface = resources.getFont(R.font.paperlogy_regular)
        assertEquals(previousHangul, paint.measureText("링큐"), 0.01f)
        assertTrue(paint.measureText("\$") < previousDollar)
    }

    @Test
    fun replacingFontPreservesEachStandardTextStyle() {
        val parent = Typography()
        val applied = getTypography(parent, Paperlogy.font)
        assertEquals(
            parent.standardStyles().map { it.copy(fontFamily = Paperlogy.font) },
            applied.standardStyles()
        )
    }

    private fun Typography.standardStyles() = listOf(
        displayLarge, displayMedium, displaySmall,
        headlineLarge, headlineMedium, headlineSmall,
        titleLarge, titleMedium, titleSmall,
        bodyLarge, bodyMedium, bodySmall,
        labelLarge, labelMedium, labelSmall
    )
}
