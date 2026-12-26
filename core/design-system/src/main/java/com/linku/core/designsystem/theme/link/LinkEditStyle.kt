package com.linku.core.designsystem.theme.link

import androidx.annotation.DrawableRes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.R
import com.linku.core.designsystem.theme.color.ThemeColorScheme

/** 링크 상세와 저장 결과의 편집 영역 규격입니다. 편집 가능 여부와 모달 노출은 화면이 결정합니다. */
object LinkEditStyle {
    /** 두 화면의 모달에는 순수 검정 40%를 사용합니다. 드롭다운의 테마 검정 50%와 구분합니다. */
    val modalScrim = Color(0x66000000)
    val fieldShape = RoundedCornerShape(18.dp)
    val aiTagShape = RoundedCornerShape(20.dp)

    /** 편집 중에도 바꿀 수 없는 URL과 AI 결과의 글자색입니다. */
    fun readOnlyContentColor(colors: ThemeColorScheme, dimmed: Boolean): Color =
        if (dimmed) colors.gray[400] else colors.black

    fun aiBorder(colors: ThemeColorScheme, dimmed: Boolean): Brush =
        if (dimmed) SolidColor(colors.gray[200]) else colors.linkuInactiveGradient

    @DrawableRes
    fun aiIcon(dimmed: Boolean): Int =
        if (dimmed) R.drawable.ic_sparkle_gray else R.drawable.ic_sparkles_colored

    /** 저장 결과의 요약 배경은 내용 유무에 따릅니다. 로딩 여부만으로 색을 바꾸지 않습니다. */
    fun summaryBackground(colors: ThemeColorScheme, empty: Boolean): Brush =
        if (empty) SolidColor(colors.gray[100]) else colors.backgroundmaincolor
}

/** 저장 결과의 카테고리와 감정 선택기에 함께 적용하는 규격입니다. */
object LinkOptionStyle {
    val chipShape = RoundedCornerShape(10.dp)
    val menuShape = RoundedCornerShape(18.dp)
    val maxMenuHeight = 264.dp

    fun textColor(colors: ThemeColorScheme, selected: Boolean): Color =
        if (selected) colors.blue[300] else colors.gray[800]

    fun fontWeight(selected: Boolean): FontWeight =
        if (selected) FontWeight.Medium else FontWeight.Normal
}
