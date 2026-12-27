package com.linku.file.presentation.deeplink

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linku.core.domain.preference.AuthPreference
import com.linku.file.domain.usecase.AcceptSharedFolderInvitationResult
import com.linku.file.domain.usecase.AcceptSharedFolderInvitationUseCase
import com.linku.file.presentation.error.UserIdNullException
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import timber.log.Timber

/**
 * 공유 폴더 초대를 수락하고, 로그인 후 이어서 처리할 초대를 한 번만 소비하도록 보관합니다.
 *
 * 보류 중인 초대 토큰은 [SavedStateHandle]에 저장되어 ViewModel이 재생성되어도
 * 복원되며, consume 함수로 읽으면 보류 상태가 즉시 해제됩니다.
 *
 * @property savedStateHandle 보류 중인 딥링크 정보를 저장하고 복원하는 상태 저장소
 * @property acceptSharedFolderInvitationUseCase 초대를 수락하고 최신 공유 폴더 목록을 함께 반환하는 유스케이스
 * @property authPreference 초대를 수락하기 전에 로그인한 사용자의 ID를 확인하는 저장소
 */
@HiltViewModel
class DeepLinkHandlerViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val acceptSharedFolderInvitationUseCase: AcceptSharedFolderInvitationUseCase,
    private val authPreference: AuthPreference,
) : ViewModel() {

    private companion object {
        const val PENDING_INVITATION_TOKEN_KEY = "pendingInvitationToken"
    }

    /** 진행 중인 초대 수락 요청입니다. 새 초대가 오거나 로그아웃하면 취소합니다. */
    private var acceptInvitationJob: Deferred<AcceptSharedFolderInvitationResult>? = null

    private var pendingInvitationToken: String
        get() = savedStateHandle[PENDING_INVITATION_TOKEN_KEY] ?: ""
        set(value) {
            savedStateHandle[PENDING_INVITATION_TOKEN_KEY] = value
        }

    /**
     * 로그인 후 처리할 공유 폴더 초대 토큰을 보류 상태로 저장합니다.
     *
     * 빈 문자열이나 공백만 전달하면 초대 토큰의 보류 상태를 해제하고 빈 문자열로 초기화합니다.
     *
     * @param token 보류할 공유 폴더 초대 토큰
     */
    fun setPendingInvitation(token: String) {
        pendingInvitationToken = token.ifBlank { "" }
    }

    /**
     * 보류 중인 공유 폴더 초대 토큰을 한 번 소비하고 빈 문자열로 초기화합니다.
     *
     * @return 보류 중이던 초대 토큰 또는 저장된 값이 없으면 빈 문자열
     */
    fun consumePendingInvitation(): String {
        val token = pendingInvitationToken
        pendingInvitationToken = ""
        return token
    }

    /**
     * 로그인한 사용자의 공유 폴더 초대를 수락합니다.
     *
     * 새 요청이 시작되면 이전 요청을 취소합니다.
     *
     * @param token 수락할 공유 폴더 초대 토큰
     * @return 초대 수락과 공유 폴더 목록 갱신을 구분한 결과. 로그인 정보가 없으면
     * [AcceptSharedFolderInvitationResult.AuthenticationRequired]
     * @throws CancellationException 호출이 취소되거나 새 요청, 로그아웃으로 요청이 취소된 경우
     */
    suspend fun acceptSharedFolderInvitation(token: String): AcceptSharedFolderInvitationResult {
        // 늦게 끝난 이전 초대가 새 초대의 이동을 덮지 않도록 취소
        acceptInvitationJob?.cancel()

        // 호출한 화면이 사라져도 서버 요청이 중간에 끊기지 않도록 viewModelScope에서 실행
        val request = viewModelScope.async(start = CoroutineStart.LAZY) {
            try {
                if (authPreference.getUserId() == null) {
                    AcceptSharedFolderInvitationResult.AuthenticationRequired(UserIdNullException())
                } else {
                    acceptSharedFolderInvitationUseCase(token)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "공유 폴더 초대 수락 실패")
                AcceptSharedFolderInvitationResult.Failure(e)
            }
        }

        acceptInvitationJob = request
        request.invokeOnCompletion {
            // 그사이 시작된 새 요청의 참조는 지우지 않음
            if (acceptInvitationJob === request) {
                acceptInvitationJob = null
            }
        }
        return request.await()
    }

    /** 보류 중인 딥링크 상태를 해제하고 진행 중인 초대 수락을 취소합니다. */
    fun clearPendingDeepLinks() {
        acceptInvitationJob?.cancel()
        acceptInvitationJob = null
        pendingInvitationToken = ""
    }
}
