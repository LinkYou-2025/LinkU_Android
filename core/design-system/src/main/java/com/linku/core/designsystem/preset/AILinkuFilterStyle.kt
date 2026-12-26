package com.linku.core.designsystem.preset

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.theme.color.ThemeColorScheme

/**
 * AI 요약 링크의 전체·카테고리 필터 칩과 드롭다운 규격입니다.
 * 칩 글자는 크기·굵기·색만 지정하고 나머지 속성은 상위 텍스트 스타일을 따릅니다.
 */
object AILinkuFilterStyle {
    val chipShape = RoundedCornerShape(10.dp)
    val chipHorizontalPadding = 15.dp
    val chipVerticalPadding = 8.dp
    val chipLabelSize = 14.sp
    val chipLabelWeight = FontWeight.Medium

    /** 전체 필터를 강조할 때만 배경을 검정으로 바꿉니다. */
    fun chipBackground(highlighted: Boolean, colors: ThemeColorScheme) =
        if (highlighted) colors.black else colors.white

    /** 카테고리 칩은 메뉴를 펼친 동안에도 기본 글자색을 유지합니다. */
    fun chipLabelColor(highlighted: Boolean, colors: ThemeColorScheme) =
        if (highlighted) colors.white else colors.gray[800]

    /** 그림자 여백을 제외한 메뉴 본체 크기입니다. 내부 여백은 스크롤 영역 밖에 둡니다. */
    val menuSize = DpSize(width = 180.dp, height = 228.dp)
    val menuShape = RoundedCornerShape(18.dp)
    val menuContentPadding = 18.dp

    // 그림자 여백은 팝업 크기에 포함하고 칩에 맞출 본체 좌표를 계산할 때 제외합니다.
    val horizontalShadowPadding = 15.dp
    val topShadowPadding = 12.dp
    val bottomShadowPadding = 18.dp

    /** 팝업을 그릴 때 현재 테마 그림자 색의 알파를 30%로 교체합니다. */
    fun menuShadow(colors: ThemeColorScheme) = Shadow(
        radius = 15.dp,
        spread = 0.dp,
        color = colors.shadowColor.copy(alpha = 0.3f),
        offset = DpOffset(x = 0.dp, y = 3.dp),
    )
}
