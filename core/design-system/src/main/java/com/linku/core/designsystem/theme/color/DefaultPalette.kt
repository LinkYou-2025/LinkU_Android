package com.linku.core.designsystem.theme.color

import androidx.compose.ui.graphics.Color

/**
 * [Basic]의 브러시와 [ThemeColorScheme]의 기본값, 과거 고정 색상 API가 공유하는 원본입니다.
 * 현재 화면의 색상은 `MaterialTheme.linkuColors`에서 읽습니다.
 */
internal object DefaultPalette {
    val blue = ColorMap(
        // 감정 막대의 20·30 단계는 일반 배경의 50 단계와 구분합니다.
        20 to Color(0xFFE5EDFF),
        30 to Color(0xFFC7D9FF),
        50 to Color(0xFFE5EDFF),
        100 to Color(0xFF95B6FF),
        200 to Color(0xFF2C6FFF),
        300 to Color(0xFF1451D5),
    )
    val purple = ColorMap(
        50 to Color(0xFFFBEFFF),
        100 to Color(0xFFE5ACF4),
        200 to Color(0xFFCB59EB),
        300 to Color(0xFF9A3AB5),
    )
    val gray = ColorMap(
        100 to Color(0xFFF5F6F9),
        200 to Color(0xFFE9EAEE),
        300 to Color(0xFFD7D9DF),
        400 to Color(0xFFB7B9BF),
        500 to Color(0xFFA1A3A9),
        600 to Color(0xFF87898F),
        700 to Color(0xFF5F6167),
        800 to Color(0xFF43454B),
    )

    val accent = Color(0xFFC800FF)
    val black = Color(0xFF000208)
    val positive = Color(0xFF35DF79)
    val negative = Color(0xFFFF5E5E)
}
