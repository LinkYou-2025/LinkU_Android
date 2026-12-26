package com.linku.core.designsystem.preset

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.linku.core.designsystem.theme.color.ThemeColorScheme

/**
 * 회전 진행률에 따라 양 끝색을 서로 반대 방향으로 보간합니다.
 * 빛나는 단계에는 로그인 화면과 동일한 테마 브러시를 그대로 사용합니다.
 */
fun splashGradient(colors: ThemeColorScheme, progress: Float, isGlowPhase: Boolean): Brush {
    val startColor = lerpColor(colors.blue[200], colors.accentColor, progress)
    val endColor = lerpColor(colors.accentColor, colors.blue[200], progress)
    return if (isGlowPhase) {
        colors.linearMainColor
    } else {
        Brush.linearGradient(
            colors = listOf(startColor, endColor),
            start = Offset(0f, 0f),
            end = Offset.Infinite,
        )
    }
}

/** 원래 스플래시처럼 각 RGBA 채널을 직접 보간합니다. [fraction]의 범위는 호출부에서 정합니다. */
fun lerpColor(start: Color, end: Color, fraction: Float): Color {
    return Color(
        red = start.red + (end.red - start.red) * fraction,
        green = start.green + (end.green - start.green) * fraction,
        blue = start.blue + (end.blue - start.blue) * fraction,
        alpha = start.alpha + (end.alpha - start.alpha) * fraction,
    )
}
