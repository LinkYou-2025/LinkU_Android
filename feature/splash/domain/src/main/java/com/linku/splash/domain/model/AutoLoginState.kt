package com.linku.splash.domain.model

/** 앱을 시작할 때 저장된 로그인 상태를 확인한 결과입니다. */
sealed class AutoLoginState {
    object Idle : AutoLoginState()
    object Checking : AutoLoginState()
    object Success : AutoLoginState()

    /**
     * 자동 로그인할 수 없는 상태입니다.
     *
     * @property cause 로그인 상태를 확인하다 발생한 예외. 저장된 로그인 상태가 없어 실패했으면 `null`
     */
    data class Failed(val cause: Throwable? = null) : AutoLoginState()
}