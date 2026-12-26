package com.linku.core.designsystem.preset

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.theme.font.Taebaek

/** 상단 바 로고는 본문 테마와 독립적으로 태백체를 사용합니다. 파일 화면은 같은 글자를 흰색으로 표시합니다. */
object LinkuLogoStyle {
    val fontFamily = Taebaek.font
    val fontSize = 24.sp
    val fontWeight = FontWeight.Normal

    /** 현재 테마 또는 호출자가 지정한 브러시를 유지하고 나머지 텍스트 속성은 상속합니다. */
    fun span(brush: Brush) = SpanStyle(
        fontSize = fontSize,
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        brush = brush,
    )
}
