package com.linku.core.designsystem.preset

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.theme.color.ThemeColorScheme

private val fileShadowColor = Color(0xFF7C7C7C)

/** 파일 바텀시트의 외곽과 입력·동작 영역에 적용하는 공통 규격입니다. */
object FileSheetStyle {
    val shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    val controlShape = RoundedCornerShape(18.dp)
    val buttonShadow = Shadow(
        radius = 10.dp,
        spread = 0.dp,
        offset = DpOffset(x = 0.dp, y = 4.dp),
        color = fileShadowColor,
        alpha = 0.25f,
    )
    val feedbackShape = RoundedCornerShape(14.dp)
    val feedbackShadow = Shadow(
        radius = 5.dp,
        spread = 0.dp,
        offset = DpOffset(x = 0.dp, y = 4.dp),
        color = Color(0xFFABABAB),
        alpha = 0.2f,
    )
    val footerShadow = Shadow(
        radius = 15.dp,
        spread = 0.dp,
        offset = DpOffset(x = 0.dp, y = (-4).dp),
        color = fileShadowColor,
        alpha = 0.3f,
    )

    /** 링크 분류 시트의 정사각형 썸네일은 선택 행의 높이를 채웁니다. */
    val categorizationThumbnailSize = 60.dp

    /** 썸네일 바깥의 그림자와 이미지 클립이 공유하는 외곽입니다. */
    val categorizationThumbnailShape = RoundedCornerShape(12.dp)

    /** 분류 썸네일에는 테마와 관계없이 검정 그림자를 3%로 적용합니다. */
    val categorizationThumbnailShadow = Shadow(
        radius = 15.dp,
        spread = 0.dp,
        offset = DpOffset(x = 0.dp, y = 4.dp),
        color = Color.Black,
        alpha = 0.03f,
    )

    /** 링크 생성 중이거나 실패한 자리에 표시할 가로 그라데이션입니다. */
    fun linkPlaceholder(colors: ThemeColorScheme) =
        Brush.horizontalGradient(listOf(colors.gray[200], colors.gray[300]))

    /** 공유 시트의 생성·적용 버튼은 비활성일 때 현재 회색 300 단계를 직접 사용합니다. */
    fun shareButtonBrush(enabled: Boolean, colors: ThemeColorScheme): Brush =
        if (enabled) colors.maincolor else SolidColor(colors.gray[300])
}

/** 파일 상단 메뉴의 외곽·선택 표시와 공유 범위 배지입니다. */
object FolderMenuStyle {
    val shape = RoundedCornerShape(18.dp)

    /** 폴더 선택과 정렬 팝업이 공유하는 그림자입니다. 두 메뉴 모두 [shape]에 맞춰 그립니다. */
    val popupShadow = Shadow(
        radius = 15.dp,
        spread = 0.dp,
        offset = DpOffset(x = 0.dp, y = 4.dp),
        color = fileShadowColor,
        alpha = 0.25f,
    )

    val sharedBadgeShape = RoundedCornerShape(14.dp)
    val sharedBadgeBackground = Color(0xFFFFE9F3)
    val sharedBadgeText = Color(0xFFFF459C)
    val sharedBadgeHeight = 35.dp
    val sharedBadgePadding = 15.dp

    /** 미선택 시에도 같은 브러시 합성 방식으로 흰 배경 위의 표시를 숨깁니다. */
    fun checkBrush(selected: Boolean, colors: ThemeColorScheme) =
        if (selected) colors.maincolor else Brush.horizontalGradient(listOf(colors.white, colors.white))

    /** 선택에 따른 굵기와 브러시만 지정하고 글꼴은 상위 텍스트를 따릅니다. */
    fun label(selected: Boolean, colors: ThemeColorScheme) = SpanStyle(
        fontSize = 15.sp,
        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        brush = if (selected) colors.maincolor else Brush.horizontalGradient(listOf(colors.black, colors.black)),
    )
}
