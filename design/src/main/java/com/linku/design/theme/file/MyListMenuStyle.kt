package com.linku.design.theme.file

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** 내 폴더의 두 메뉴가 공유하는 외곽과 본체 크기입니다. 앵커 위치와 클릭 영역은 화면에서 계산합니다. */
object MyListMenuStyle {
    val shape = RoundedCornerShape(18.dp)
    val shadow = Shadow(
        radius = 15.dp,
        spread = 0.dp,
        offset = DpOffset(x = 0.dp, y = 4.dp),
        color = Color(0xFF7C7C7C),
        alpha = 0.25f,
    )

    // 그림자 여백은 메뉴 바깥을 눌러 닫는 영역과 정확히 일치해야 합니다.
    val shadowHorizontalPadding = 15.dp
    val shadowTopPadding = 11.dp
    val shadowBottomPadding = 19.dp

    val parentWidth = 205.dp
    val parentHeight = 264.dp
    val subWidth = 168.dp
    val subMaxHeight = 234.dp
    val parentPopupWidth = parentWidth + shadowHorizontalPadding * 2
    val subPopupWidth = subWidth + shadowHorizontalPadding * 2
}
