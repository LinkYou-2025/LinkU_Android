package com.linku.mypage.presentation.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * 알림 설정 화면이 처음 활성화되거나 시스템 설정에서 돌아올 때 [onResume]을 호출합니다.
 *
 * 관찰자는 [LocalLifecycleOwner]가 바뀌면 이전 소유자에서 해제하고 화면을 떠날 때도 제거합니다.
 * 같은 소유자에서는 최초 등록 당시 콜백을 유지하며 재구성만으로 다시 등록하지 않습니다.
 */
@Composable
internal fun OnResumeEffect(
    onResume: () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onResume()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}
