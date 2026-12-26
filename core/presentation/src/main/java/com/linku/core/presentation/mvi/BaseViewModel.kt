package com.linku.core.presentation.mvi

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

/**
 * 화면 상태, 사용자 입력, 일회성 이벤트를 같은 방식으로 다루기 위한 ViewModel의 기반 클래스입니다.
 *
 * 상태를 바꾸고 이벤트를 보내는 함수는 하위 클래스에서만 부를 수 있습니다. 화면은 [state]와 [events]를
 * 읽고 [onAction]으로 입력을 전달합니다. 상태에 비밀번호 같은 민감한 값이 있을 수 있으므로 이 클래스에서는
 * 상태나 액션을 로그로 남기지 않습니다.
 *
 * @param S 화면이 계속 보여 줄 정보를 담는 상태 타입
 * @param A 화면이 처리를 맡기는 사용자 입력 타입. 입력이 없으면 [Nothing]
 * @param E 이동이나 알림처럼 한 번만 처리할 이벤트 타입. 이벤트가 없으면 [Nothing]
 * @param initialState 화면이 처음 그릴 상태
 */
abstract class BaseViewModel<S, A, E>(initialState: S) : ViewModel() {

    private val _state = MutableStateFlow(initialState)

    /** 화면이 그릴 현재 상태입니다. */
    val state: StateFlow<S> = _state.asStateFlow()

    // 화면이 가려진 동안 쌓인 이벤트도 버려지지 않도록 용량을 제한하지 않음
    private val _events = Channel<E>(Channel.UNLIMITED)

    /**
     * 발생한 순서대로 한 번씩만 전달되는 이벤트입니다.
     *
     * 수집하는 곳이 여럿이면 이벤트가 나뉘어 전달되므로 한 화면에서만 [ObserveAsEvents]로 수집합니다.
     */
    val events: Flow<E> = _events.receiveAsFlow()

    /**
     * 화면에서 발생한 사용자 입력을 처리합니다.
     *
     * @param action 입력의 종류와 값
     */
    abstract fun onAction(action: A)

    /**
     * 현재 상태를 바탕으로 새 상태를 만들어 반영합니다.
     *
     * @param reducer 현재 상태를 받아 새 상태를 돌려주는 함수. 동시에 갱신하면 다시 실행될 수 있으므로
     * 상태 계산만 해야 함
     */
    protected fun updateState(reducer: S.() -> S) {
        _state.update(reducer)
    }

    /**
     * 화면에 일회성 이벤트를 보냅니다. 수집하는 화면이 없으면 다시 수집할 때까지 보관합니다.
     *
     * @param event 화면이 한 번만 처리할 이벤트
     */
    protected fun sendEvent(event: E) {
        _events.trySend(event)
    }
}
