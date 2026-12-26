package com.linku.core.designsystem.component

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.theme.color.ThemeColorScheme

/** 링크 카드와 로딩 자리 표시자, 외부 그림자가 함께 따라야 하는 외곽과 이미지 규격입니다. */
object LinkCardStyle {
    val shape = RoundedCornerShape(18.dp)
    val contentPadding = 10.dp
    val thumbnailSize = 85.dp
    val thumbnailShape = RoundedCornerShape(12.dp)
    val thumbnailSpacing = 14.dp
    val tagShape = RoundedCornerShape(6.dp)
    val domainIconSize = 22.dp

    /** 삭제 메뉴의 그림자와 배경을 같은 외곽에 맞춥니다. */
    val deleteMenuShape = RoundedCornerShape(14.dp)

    /** 테마가 바뀌면 현재 색상을 적용해 삭제 메뉴 그림자를 다시 구성합니다. */
    fun deleteMenuShadow(colors: ThemeColorScheme) = Shadow(
        radius = 15.dp,
        spread = 0.dp,
        offset = DpOffset(x = 0.dp, y = 3.dp),
        color = colors.deleteLinkItemModalShadowColor,
        alpha = 0.3f,
    )
}
