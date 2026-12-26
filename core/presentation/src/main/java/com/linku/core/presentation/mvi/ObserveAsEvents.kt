package com.linku.core.presentation.mvi

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * 화면이 보이는 동안에만 일회성 이벤트를 수집하는 컴포저블입니다.
 *
 * 화면이 가려지면 수집을 멈춥니다. [BaseViewModel.events]는 그동안 생긴 이벤트를 보관하므로 화면이 다시
 * 보일 때 이어서 처리합니다.
 *
 * @param events 수집할 이벤트 흐름
 * @param onEvent 이벤트를 하나 꺼낼 때마다 메인 스레드에서 부르는 콜백
 */
@Composable
fun <E> ObserveAsEvents(events: Flow<E>, onEvent: (E) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current

    // 콜백이 바뀌어도 수집을 다시 시작하지 않고 최신 콜백을 부름
    val currentOnEvent by rememberUpdatedState(onEvent)

    // 다른 ViewModel의 이벤트나 다른 생명주기로 바뀔 때만 다시 수집함
    LaunchedEffect(events, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // 채널에서 꺼낸 직후 수집이 취소되어 이벤트가 사라지지 않도록 꺼낸 자리에서 바로 처리함
            withContext(Dispatchers.Main.immediate) {
                events.collect { currentOnEvent(it) }
            }
        }
    }
}
