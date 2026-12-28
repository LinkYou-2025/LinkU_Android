package com.linku.core.designsystem.component

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.theme.color.ThemeColorScheme
import com.linku.core.designsystem.util.scaler

/** 하단 버튼과 단독 버튼이 공유하는 채움, 외곽과 내부 여백입니다. */
object GradientButtonStyle {
    val shape = RoundedCornerShape(18.dp)

    /** 고정 모서리와 달리 세로 여백은 현재 화면의 시안 배율을 따릅니다. */
    val verticalPadding: Dp
        @Composable get() = 19.scaler

    /** 활성 여부는 화면이 결정하며 현재 색상 테마의 브러시를 선택합니다. */
    fun brush(enabled: Boolean, colors: ThemeColorScheme): Brush =
        if (enabled) colors.maincolor else colors.inactiveColor
}
