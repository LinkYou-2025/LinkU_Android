package com.linku.core.designsystem.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * 시스템 바 아이콘의 색을 현재 화면의 배경에 맞춰 바꿉니다.
 *
 * 창마다 한 곳에서만 호출해야 서로의 색을 덮어쓰지 않습니다. 바를 숨기거나 배경을 칠하지 않으며, 투명한
 * 바는 Activity의 `enableEdgeToEdge()`가 설정합니다. Activity가 없는 Preview에서는 아무것도 하지 않습니다.
 *
 * @param statusBarDarkIcons `true`면 상태 바 아이콘을 검은색으로, `false`면 흰색으로 표시
 * @param navigationBarDarkIcons `true`면 시스템 내비게이션 바 아이콘을 검은색으로, `false`면 흰색으로 표시
 */
@Composable
fun SystemBarIcons(
    statusBarDarkIcons: Boolean,
    navigationBarDarkIcons: Boolean,
) {
    val view = LocalView.current

    // 창에 접근하는 호출이므로 리컴포지션마다가 아니라 색이 바뀔 때만 적용
    DisposableEffect(view, statusBarDarkIcons, navigationBarDarkIcons) {
        view.context.findActivityOrNull()?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                // 이름의 Light는 바의 배경을 가리켜, true면 아이콘이 검은색이 됨
                isAppearanceLightStatusBars = statusBarDarkIcons
                isAppearanceLightNavigationBars = navigationBarDarkIcons
            }
        }
        onDispose {}
    }
}

/**
 * [Context]를 감싼 [ContextWrapper]를 벗겨 가며 [Activity]를 찾습니다.
 *
 * @return 찾은 [Activity]. Preview처럼 Activity가 없으면 `null`
 */
private fun Context.findActivityOrNull(): Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}
