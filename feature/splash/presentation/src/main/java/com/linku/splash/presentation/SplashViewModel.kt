package com.linku.splash.presentation

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.preference.NotificationPreference
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.splash.domain.model.AutoLoginState
import com.linku.splash.domain.usecase.AutoLoginUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * 스플래시 화면의 알림 권한 요청 여부와 자동 로그인 결과에 따른 첫 화면 결정을 담당하는 ViewModel입니다.
 *
 * @param notificationPreference 알림 설정 저장소
 * @param authPreference 로그인 세션 저장소
 * @param autoLoginUseCase 저장된 로그인 상태로 자동 로그인이 가능한지 확인하는 UseCase
 */
@HiltViewModel
internal class SplashViewModel @Inject constructor(
    private val notificationPreference: NotificationPreference,
    private val authPreference: AuthPreference,
    private val autoLoginUseCase: AutoLoginUseCase,
) : BaseViewModel<SplashState, SplashAction, SplashEvent>(SplashState()) {

    /** 권한 확인을 시작했는지 여부. 권한 창이 열린 동안 화면이 다시 만들어져도 유지됨 */
    private var isPermissionCheckStarted = false

    /** 첫 화면을 정하기 시작했는지 여부. 자동 로그인 중에 화면이 다시 만들어져도 유지됨 */
    private var isDestinationDecisionStarted = false

    override fun onAction(action: SplashAction) {
        when (action) {
            is SplashAction.OnPermissionCheck -> checkPermission(action.isPermissionRequired)
            SplashAction.OnPermissionResult -> updateState { copy(isPermissionChecked = true) }
            SplashAction.OnAnimationFinish -> decideDestination()
        }
    }

    /**
     * 시스템 알림 권한 창을 띄운 적이 없으면 한 번만 띄우게 합니다.
     *
     * @param isPermissionRequired 알림에 런타임 권한이 필요한 기기인지 여부
     */
    private fun checkPermission(isPermissionRequired: Boolean) {
        if (isPermissionCheckStarted) return
        isPermissionCheckStarted = true

        viewModelScope.launch {
            if (!isPermissionRequired || notificationPreference.isSystemPermissionRequested()) {
                updateState { copy(isPermissionChecked = true) }
                return@launch
            }

            // 창을 띄운 채 앱이 종료돼도 다음 실행에서 다시 묻지 않도록 먼저 기록
            notificationPreference.setSystemPermissionRequested(true)
            sendEvent(SplashEvent.RequestNotificationPermission)
        }
    }

    /** 자동 로그인 결과에 따라 첫 화면을 한 번만 정합니다. 저장된 토큰이 없으면 바로 로그인 화면으로 보냅니다. */
    private fun decideDestination() {
        if (isDestinationDecisionStarted) return
        isDestinationDecisionStarted = true

        viewModelScope.launch {
            if (authPreference.getRefreshToken().isNullOrBlank()) {
                sendEvent(SplashEvent.NavigateToLogin)
                return@launch
            }

            val result = autoLoginUseCase()

            // 로그인한 적이 없어 실패한 경우에는 원인이 없으므로 예외가 났을 때만 기록
            if (result is AutoLoginState.Failed && result.cause != null) {
                Timber.tag("SplashViewModel").e(result.cause, "자동 로그인 실패")
            }

            sendEvent(
                if (result is AutoLoginState.Success) SplashEvent.NavigateToHome else SplashEvent.NavigateToLogin
            )
        }
    }
}

/**
 * 스플래시 화면의 상태입니다.
 *
 * @property isPermissionChecked 알림 권한 확인이 끝나 애니메이션을 시작해도 되는지 여부
 */
internal data class SplashState(val isPermissionChecked: Boolean = false)

/** 스플래시 화면이 ViewModel에 처리를 맡기는 입력입니다. */
internal sealed interface SplashAction {

    /**
     * 화면이 만들어져 알림 권한을 확인할 때 보냅니다. 확인하는 중이거나 끝났으면 무시합니다.
     *
     * @property isPermissionRequired 알림에 런타임 권한이 필요한 기기인지 여부
     */
    data class OnPermissionCheck(val isPermissionRequired: Boolean) : SplashAction

    /** 시스템 권한 창이 닫혔을 때 보냅니다. 허용했는지는 구분하지 않습니다. */
    data object OnPermissionResult : SplashAction

    /** 애니메이션이 끝나 첫 화면을 정할 때 보냅니다. 정하는 중이거나 정했으면 무시합니다. */
    data object OnAnimationFinish : SplashAction
}

/** 스플래시 화면이 한 번만 처리하는 이벤트입니다. */
internal sealed interface SplashEvent {

    /** 시스템 알림 권한 창을 띄웁니다. */
    data object RequestNotificationPermission : SplashEvent

    /** 자동 로그인에 성공해 홈으로 이동합니다. */
    data object NavigateToHome : SplashEvent

    /** 자동 로그인할 수 없어 로그인 화면으로 이동합니다. */
    data object NavigateToLogin : SplashEvent
}
