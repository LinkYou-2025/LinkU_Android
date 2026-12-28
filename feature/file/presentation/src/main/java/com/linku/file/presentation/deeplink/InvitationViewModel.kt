package com.linku.file.presentation.deeplink

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.file.domain.model.InvitationError
import com.linku.file.domain.usecase.AcceptSharedFolderInvitationUseCase
import com.linku.file.presentation.navigation.FileInitialLocation
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * 초대 링크 하나를 처리하는 ViewModel입니다. 초대를 열 때마다 새로 만들어집니다.
 *
 * 만들어질 때 초대를 한 번 처리하므로 화면이 회전해도 다시 요청하지 않습니다. 처리하는 동안 화면은 항상
 * 진행 표시만 보여 주므로 상태와 액션이 없습니다.
 *
 * @param token 화면이 받은 초대 토큰. 링크에 토큰이 없으면 빈 문자열
 * @param acceptSharedFolderInvitationUseCase 초대를 수락하고 공유폴더 목록을 갱신
 * @param authPreference 로그인한 사용자가 있는지 확인
 */
@HiltViewModel(assistedFactory = InvitationViewModel.Factory::class)
internal class InvitationViewModel @AssistedInject constructor(
    @Assisted token: String,
    private val acceptSharedFolderInvitationUseCase: AcceptSharedFolderInvitationUseCase,
    private val authPreference: AuthPreference,
) : BaseViewModel<Unit, Nothing, InvitationEvent>(Unit) {

    init {
        viewModelScope.launch {
            val event = try {
                handleInvitation(token.trim())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag("InvitationViewModel").e(e, "로그인 정보 확인 실패")
                InvitationEvent.Failed(InvitationFailureReason.UNKNOWN, isLoggedIn = false)
            }
            sendEvent(event)
        }
    }

    override fun onAction(action: Nothing) = Unit

    /**
     * 로그인 상태를 확인하고 초대를 수락합니다.
     *
     * @param token 앞뒤 공백을 뺀 초대 토큰. 링크에 토큰이 없으면 빈 문자열
     * @return 화면이 수행할 이동과 안내
     */
    private suspend fun handleInvitation(token: String): InvitationEvent {
        val isLoggedIn = !authPreference.getRefreshToken().isNullOrBlank() &&
            authPreference.getUserId() != null

        // 처리할 수 없는 링크로 로그인을 요구하지 않도록 로그인 상태보다 먼저 확인
        if (token.isEmpty()) {
            return InvitationEvent.Failed(InvitationFailureReason.INVALID, isLoggedIn)
        }
        if (!isLoggedIn) {
            return InvitationEvent.LoginRequired(token, isSessionExpired = false)
        }

        return when (val result = acceptSharedFolderInvitationUseCase(token)) {
            is AppResult.Success -> InvitationEvent.OpenFile(
                location = result.data.toFileInitialLocation(),
                isRefreshFailed = result.data.sharedFolders == null,
            )

            is AppResult.Failure -> result.error.toEvent(token)
        }
    }

    /**
     * 수락하지 못한 이유를 화면이 수행할 이동과 안내로 바꿉니다.
     *
     * @param token 로그인한 뒤 다시 처리할 초대 토큰
     */
    private fun InvitationError.toEvent(token: String): InvitationEvent {
        val reason = when (this) {
            InvitationError.Invalid -> InvitationFailureReason.INVALID
            is InvitationError.Data -> when (error) {
                DataError.Network.UNAUTHORIZED ->
                    return InvitationEvent.LoginRequired(token, isSessionExpired = true)

                DataError.Network.NO_INTERNET, DataError.Network.TIMEOUT ->
                    InvitationFailureReason.NETWORK

                else -> InvitationFailureReason.UNKNOWN
            }
        }
        return InvitationEvent.Failed(reason, isLoggedIn = true)
    }

    /** 이동 인자를 받아 ViewModel을 만드는 팩토리입니다. */
    @AssistedFactory
    interface Factory {
        fun create(token: String): InvitationViewModel
    }
}
