package com.linku.core.designsystem.theme.font

import androidx.compose.ui.text.font.FontFamily

/**
 * 링큐에서 공급하는 글꼴 묶음입니다. 현재 글꼴은 `MaterialTheme.linkuFont.font`로 읽습니다.
 * [Paperlogy]가 기본이며 [Laundrygothic]과 [Taebaek]은 전용 서체가 필요한 곳에서도 사용합니다.
 *
 * @property font 굵기와 스타일에 따라 실제 글꼴을 선택하는 패밀리입니다.
 */
sealed class ThemeFontScheme(
    val font: FontFamily,
)
