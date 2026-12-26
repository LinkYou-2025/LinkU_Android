package com.linku.core.designsystem.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 현재 화면의 배경색을 상위 Scaffold에 보고하기 위한 채널입니다.
 *
 * 호스트가 실제 Scaffold 배경 상태와 연결하며 공급자가 없으면 보고를 무시합니다.
 * 화면은 [ReportScaffoldBackground]로 표시할 색을 전달합니다.
 */
val LocalScaffoldBackgroundReporter = staticCompositionLocalOf<(Color) -> Unit> { {} }

/**
 * 진입 시 화면의 배경색을 보고합니다. [color]가 바뀌면 기존 효과가 흰색을 보고한 다음
 * 새 색을 보고하고, 화면을 벗어날 때도 흰색을 보고합니다. 보고 함수 자체는 효과의 키가 아닙니다.
 *
 * 시스템 내비게이션 바 뒤로 비치는 상위 Scaffold의 containerColor를 화면의 실제
 * 배경색과 맞춰서, 화면 전환 시 배경색이 안 맞아 보이는 깜빡임을 없애기 위한 용도입니다.
 *
 * @param color 이 화면이 컴포지션에 있는 동안 상위 Scaffold에 반영할 배경색
 */
@Composable
fun ReportScaffoldBackground(color: Color) {
    val reportBackground = LocalScaffoldBackgroundReporter.current

    DisposableEffect(color) {
        reportBackground(color)
        onDispose { reportBackground(Color.White) }
    }
}
