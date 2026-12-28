package com.linku.file.presentation.deeplink

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.file.domain.usecase.AcceptSharedFolderInvitationResult
import com.linku.file.domain.usecase.AcceptSharedFolderInvitationUseCase
import com.linku.file.presentation.navigation.FileInitialLocation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * 초대 링크 하나를 처리하는 ViewModel입니다. [InvitationScreen]을 띄우는 백스택 항목마다 만들어집니다.
 *
 * 만들어질 때 초대를 한 번 처리하므로 화면이 회전해도 다시 요청하지 않습니다. 처리하는 동안 화면은 항상
 * 진행 표시만 보여 주므로 상태와 액션이 없습니다.
 *
 * @param savedStateHandle 화면이 받은 초대 토큰을 제공
 * @param acceptSharedFolderInvitationUseCase 초대를 수락하고 공유폴더 목록을 갱신
 * @param authPreference 로그인한 사용자가 있는지 확인
 */
@HiltViewModel
internal class InvitationViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val acceptSharedFolderInvitationUseCase: AcceptSharedFolderInvitationUseCase,
    private val authPreference: AuthPreference,
) : BaseViewModel<Unit, Nothing, InvitationEvent>(Unit) {

    init {
        val token = savedStateHandle.get<String>(InvitationRoute.ARG_TOKEN).orEmpty().trim()

        viewModelScope.launch {
            val event = try {
                handleInvitation(token)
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
            is AcceptSharedFolderInvitationResult.Accepted ->
                InvitationEvent.OpenFile(result.toFileInitialLocation())

            // 이미 수락했으므로 목록을 다시 불러올 수 있는 공유폴더 그룹을 엶
            is AcceptSharedFolderInvitationResult.AcceptedButRefreshFailed ->
                InvitationEvent.OpenFile(
                    location = FileInitialLocation.SharedFolderGroups,
                    isRefreshFailed = true,
                )

            is AcceptSharedFolderInvitationResult.AuthenticationRequired ->
                InvitationEvent.LoginRequired(token, isSessionExpired = true)

            is AcceptSharedFolderInvitationResult.InvalidInvitation ->
                InvitationEvent.Failed(InvitationFailureReason.INVALID, isLoggedIn = true)

            is AcceptSharedFolderInvitationResult.NetworkFailure ->
                InvitationEvent.Failed(InvitationFailureReason.NETWORK, isLoggedIn = true)

            is AcceptSharedFolderInvitationResult.Failure ->
                InvitationEvent.Failed(InvitationFailureReason.UNKNOWN, isLoggedIn = true)
        }
    }
}
