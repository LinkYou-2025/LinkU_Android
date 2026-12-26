package com.linku.core.designsystem.preset

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.modifier.ShadowStyle
import com.linku.core.designsystem.theme.color.ThemeColorScheme

/**
 * 공지와 FAQ 카드의 공통 외곽과 고도 그림자입니다. 구성 시 현재 테마의 검정에 2% 알파를 적용합니다.
 * 그림자 다음의 명시적 클립에도 같은 형상을 사용하고, 내부 여백은 각 카드에서 정합니다.
 */
fun noticeAndFaqCardShadow(colors: ThemeColorScheme): ShadowStyle {
    val shadowColor = colors.black.copy(alpha = 0.02f)
    return ShadowStyle(
        elevation = 1.dp,
        shape = RoundedCornerShape(18.dp),
        ambientColor = shadowColor,
        spotColor = shadowColor,
    )
}
