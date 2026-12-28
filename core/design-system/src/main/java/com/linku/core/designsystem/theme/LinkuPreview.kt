package com.linku.core.designsystem.theme

import androidx.compose.runtime.Composable

/**
 * 기본 [ThemeProvider]로 Preview 콘텐츠를 감쌉니다. `LocalStatusBarDarkIcons`를 읽는 화면은
 * Preview에서도 호스트가 담당하는 이 상태를 별도로 공급해야 합니다.
 */
@Composable
fun LinkuPreview(content: @Composable () -> Unit) {
    ThemeProvider {
        content()
    }
}
