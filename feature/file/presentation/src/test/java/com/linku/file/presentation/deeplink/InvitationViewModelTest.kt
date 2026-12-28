package com.linku.file.presentation.deeplink

import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.unsupported
import com.linku.file.domain.model.InvitationError
import com.linku.file.domain.model.InvitationInfo
import com.linku.file.domain.model.SharedFolderInfo
import com.linku.file.domain.repository.FakeFolderRepository
import com.linku.file.domain.repository.InvitationRepository
import com.linku.file.domain.usecase.AcceptSharedFolderInvitationUseCase
import com.linku.file.presentation.folder
import com.linku.file.presentation.navigation.FileInitialLocation
import com.linku.file.presentation.offline
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** 초대를 처리한 결과마다 화면이 수행할 이동과 안내를 확인합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class InvitationViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val folderRepository = FakeFolderRepository()
    private val invitationRepository = FakeInvitationRepository()

    // ===== 수락 =====

    @Test
    fun `초대를 수락하면 수락한 폴더를 열도록 알린다`() = runTest {
        folderRepository.onGetSharedFolders = {
            AppResult.Success(
                listOf(SharedFolderInfo(userId = 2L, nickname = "소유자", folders = listOf(folder(FOLDER_ID, "캠핑")))),
            )
        }

        val event = handleInvitation(token = " token ")

        assertEquals(
            InvitationEvent.OpenFile(
                FileInitialLocation.SharedFolder(
                    ownerUserId = 2L,
                    ownerNickname = "소유자",
                    folderId = FOLDER_ID,
                    folderName = "캠핑",
                ),
            ),
            event,
        )
        assertEquals(listOf("token"), invitationRepository.acceptedTokens)
    }

    @Test
    fun `수락한 뒤 목록을 갱신하지 못하면 안내하고 공유폴더 그룹을 연다`() = runTest {
        folderRepository.onGetSharedFolders = { offline }

        assertEquals(
            InvitationEvent.OpenFile(FileInitialLocation.SharedFolderGroups, isRefreshFailed = true),
            handleInvitation(),
        )
    }

    // ===== 로그인 =====

    @Test
    fun `로그인하지 않았으면 수락을 요청하지 않고 로그인한 뒤 이어서 처리하게 한다`() = runTest {
        val expected = InvitationEvent.LoginRequired("token", isSessionExpired = false)

        assertEquals(expected, handleInvitation(refreshToken = null))
        assertEquals(expected, handleInvitation(refreshToken = ""))
        assertEquals(expected, handleInvitation(onGetUserId = { null }))
        assertTrue(invitationRepository.acceptedTokens.isEmpty())
    }

    @Test
    fun `수락을 요청했다가 인증이 거절되면 세션이 만료됐다고 알린다`() = runTest {
        invitationRepository.onAccept = {
            AppResult.Failure(InvitationError.Data(DataError.Network.UNAUTHORIZED))
        }

        assertEquals(
            InvitationEvent.LoginRequired("token", isSessionExpired = true),
            handleInvitation(),
        )
    }

    @Test
    fun `로그인 정보를 읽지 못하면 실패를 알리고 로그인하지 않은 것으로 처리한다`() = runTest {
        assertEquals(
            InvitationEvent.Failed(InvitationFailureReason.UNKNOWN, isLoggedIn = false),
            handleInvitation(onGetUserId = { throw IllegalStateException() }),
        )
    }

    // ===== 실패 =====

    @Test
    fun `토큰이 없으면 로그인을 요구하지 않고 유효하지 않은 초대로 알린다`() = runTest {
        assertEquals(
            InvitationEvent.Failed(InvitationFailureReason.INVALID, isLoggedIn = true),
            handleInvitation(token = "   "),
        )
        assertEquals(
            InvitationEvent.Failed(InvitationFailureReason.INVALID, isLoggedIn = false),
            handleInvitation(token = "", refreshToken = null),
        )
        assertTrue(invitationRepository.acceptedTokens.isEmpty())
    }

    @Test
    fun `수락하지 못한 이유를 구분해 알린다`() = runTest {
        val reasons = mapOf(
            InvitationError.Invalid to InvitationFailureReason.INVALID,
            InvitationError.Data(DataError.Network.NO_INTERNET) to InvitationFailureReason.NETWORK,
            InvitationError.Data(DataError.Network.TIMEOUT) to InvitationFailureReason.NETWORK,
            InvitationError.Data(DataError.Network.SERVER_ERROR) to InvitationFailureReason.UNKNOWN,
            InvitationError.Data(DataError.Network.UNKNOWN) to InvitationFailureReason.UNKNOWN,
        )

        reasons.forEach { (error, reason) ->
            invitationRepository.onAccept = { AppResult.Failure(error) }

            assertEquals("$error", InvitationEvent.Failed(reason, isLoggedIn = true), handleInvitation())
        }
    }

    @Test
    fun `로그인 이벤트를 문자열로 바꿔도 초대 토큰이 드러나지 않는다`() {
        val event = InvitationEvent.LoginRequired("secret-token", isSessionExpired = true)

        assertFalse(event.toString().contains("secret-token"))
    }

    /**
     * 초대 화면을 열어 처리한 결과로 받은 이벤트를 반환합니다.
     *
     * @param token 화면이 받은 초대 토큰. 링크에 토큰이 없으면 빈 문자열
     * @param refreshToken 기기에 저장된 refresh 토큰
     * @param onGetUserId 로그인한 사용자의 ID를 돌려주는 동작
     */
    private suspend fun handleInvitation(
        token: String = "token",
        refreshToken: String? = "refresh",
        onGetUserId: suspend () -> Long? = { 1L },
    ): InvitationEvent {
        val viewModel = InvitationViewModel(
            token = token,
            acceptSharedFolderInvitationUseCase = AcceptSharedFolderInvitationUseCase(
                invitationRepository = invitationRepository,
                folderRepository = folderRepository,
            ),
            authPreference = object : AuthPreference by unsupported() {
                override suspend fun getRefreshToken(): String? = refreshToken
                override suspend fun getUserId(): Long? = onGetUserId()
            },
        )
        return viewModel.events.first()
    }

    /** 수락한 토큰을 기록하고 테스트가 정한 결과를 돌려주는 [InvitationRepository]입니다. */
    private class FakeInvitationRepository : InvitationRepository {
        val acceptedTokens = mutableListOf<String>()
        var onAccept: suspend (token: String) -> AppResult<Long, InvitationError> =
            { AppResult.Success(FOLDER_ID) }

        override suspend fun getInvitationInfo(token: String): AppResult<InvitationInfo, InvitationError> =
            error("이 테스트에서 사용하지 않는 호출입니다.")

        override suspend fun acceptInvitation(token: String): AppResult<Long, InvitationError> {
            acceptedTokens += token
            return onAccept(token)
        }
    }

    private companion object {
        /** 초대를 수락하면 참여하게 되는 폴더의 ID입니다. */
        const val FOLDER_ID = 10L
    }
}
