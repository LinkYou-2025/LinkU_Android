package com.linku.core.designsystem.theme.color

import androidx.compose.ui.graphics.Brush

/**
 * 기본 색상 공급자입니다. 일반 UI에서는 `MaterialTheme.linkuColors`로 현재 공급값을 읽습니다.
 * 메인 그라데이션은 강조색으로 끝나고, 배경은 보라색 200 단계로 끝납니다.
 */
data object Basic : ThemeColorScheme(
    maincolor = Brush.horizontalGradient(
        listOf(DefaultPalette.blue[200], DefaultPalette.accent)
    ),
    backgroundmaincolor = Brush.horizontalGradient(
        listOf(
            DefaultPalette.blue[200].copy(alpha = 0.1f),
            DefaultPalette.purple[200].copy(alpha = 0.1f)
        )
    ),
)
