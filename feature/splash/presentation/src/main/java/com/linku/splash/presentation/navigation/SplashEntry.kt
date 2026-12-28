package com.linku.splash.presentation.navigation

import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.linku.core.navigation.key.SplashKey
import com.linku.splash.presentation.Splash
import kotlinx.coroutines.launch

/**
 * 스플래시 화면을 등록합니다.
 *
 * 자동 로그인 결과는 이 모듈이 판단하고, 결과에 따른 이동은 호출한 쪽이 콜백으로 이어받습니다.
 *
 * @param onNavigateToHome 자동 로그인에 성공했을 때의 콜백. 끝나기 전에 스플래시가 초대 화면으로 바뀌면
 * 취소됨
 * @param onNavigateToLogin 자동 로그인할 수 없을 때의 콜백
 */
fun EntryProviderScope<NavKey>.splashEntry(
    onNavigateToHome: suspend () -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    entry<SplashKey> {
        val splashScope = rememberCoroutineScope()

        Splash(
            onNavigateToHome = { splashScope.launch { onNavigateToHome() } },
            onNavigateToLogin = onNavigateToLogin,
        )
    }
}
