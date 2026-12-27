package com.linku.file.presentation.deeplink

import androidx.lifecycle.SavedStateHandle
import com.linku.core.domain.usecase.FakeAuthPreference
import com.linku.file.domain.model.InvitationInfo
import com.linku.file.domain.model.SharedFolderInfo
import com.linku.file.domain.repository.FakeFolderRepository
import com.linku.file.domain.repository.InvitationRepository
import com.linku.file.domain.usecase.AcceptSharedFolderInvitationResult
import com.linku.file.domain.usecase.AcceptSharedFolderInvitationUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * 공유 폴더 초대 수락과, 로그인 후 이어서 처리할 딥링크 상태의 저장, 복원 및 일회성 소비 계약을 검증합니다.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DeepLinkHandlerViewModelTest {
    private val folderRepository = FakeFolderRepository()
    private val invitationRepository = FakeInvitationRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * 지정한 [SavedStateHandle]을 사용하는 딥링크 상태 ViewModel을 생성합니다.
     *
     * @param savedStateHandle 테스트할 보류 딥링크 상태 저장소
     * @param onGetUserId 로그인한 사용자의 ID를 돌려주는 동작
     * @return 전달한 저장소를 사용하는 [DeepLinkHandlerViewModel]
     */
    private fun createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        onGetUserId: suspend () -> Long? = { 1L },
    ): DeepLinkHandlerViewModel = DeepLinkHandlerViewModel(
        savedStateHandle = savedStateHandle,
        acceptSharedFolderInvitationUseCase = AcceptSharedFolderInvitationUseCase(
            invitationRepository = invitationRepository,
            folderRepository = folderRepository,
        ),
        authPreference = FakeAuthPreference(onGetUserId = onGetUserId),
    )

    @Test
    fun `pending invitation token defaults to an empty string`() {
        val viewModel = createViewModel()

        assertEquals("", viewModel.consumePendingInvitation())
    }

    @Test
    fun `blank invitation token is not stored`() {
        val viewModel = createViewModel()

        viewModel.setPendingInvitation("   ")

        assertEquals("", viewModel.consumePendingInvitation())
    }

    @Test
    fun `pending invitation token is consumed only once`() {
        val viewModel = createViewModel()

        viewModel.setPendingInvitation("invitation-token")

        assertEquals("invitation-token", viewModel.consumePendingInvitation())
        assertEquals("", viewModel.consumePendingInvitation())
    }

    @Test
    fun `clearing pending deep links removes the pending invitation`() {
        val viewModel = createViewModel()

        viewModel.setPendingInvitation("invitation-token")

        viewModel.clearPendingDeepLinks()

        assertEquals("", viewModel.consumePendingInvitation())
    }

    @Test
    fun `pending invitation token is restored from saved state`() {
        val savedStateHandle = SavedStateHandle()

        createViewModel(savedStateHandle).setPendingInvitation("invitation-token")

        assertEquals(
            "invitation-token",
            createViewModel(savedStateHandle).consumePendingInvitation()
        )
    }

    @Test
    fun `초대를 수락하면 수락한 폴더와 최신 공유 폴더 목록을 반환한다`() = runTest {
        val sharedFolders = listOf(SharedFolderInfo(userId = 2L, nickname = "소유자", folders = emptyList()))
        folderRepository.onGetSharedFolders = { sharedFolders }

        val result = createViewModel().acceptSharedFolderInvitation("token")

        assertEquals(AcceptSharedFolderInvitationResult.Accepted(FOLDER_ID, sharedFolders), result)
    }

    @Test
    fun `로그인 정보가 없으면 수락을 요청하지 않고 인증이 필요하다고 알린다`() = runTest {
        val result = createViewModel(onGetUserId = { null }).acceptSharedFolderInvitation("token")

        assertTrue(result is AcceptSharedFolderInvitationResult.AuthenticationRequired)
        assertEquals(emptyList<String>(), invitationRepository.acceptedTokens)
    }

    @Test
    fun `로그인 정보를 읽지 못하면 실패를 반환한다`() = runTest {
        val cause = IllegalStateException("읽기 실패")

        val result = createViewModel(onGetUserId = { throw cause }).acceptSharedFolderInvitation("token")

        // 코루틴이 예외를 복제할 수 있어 원인의 종류와 문구만 비교
        assertTrue(result is AcceptSharedFolderInvitationResult.Failure)
        assertEquals(cause.message, (result as AcceptSharedFolderInvitationResult.Failure).cause.message)
    }

    @Test
    fun `초대를 연달아 열면 이전 요청을 취소하고 마지막 초대만 수락한다`() = runTest {
        val firstResponse = CompletableDeferred<Long>()
        invitationRepository.onAccept = { token -> if (token == "first") firstResponse.await() else FOLDER_ID }
        val viewModel = createViewModel()
        val first = async(UnconfinedTestDispatcher(testScheduler)) {
            runCatching { viewModel.acceptSharedFolderInvitation("first") }
        }

        val second = viewModel.acceptSharedFolderInvitation("second")

        assertTrue(second is AcceptSharedFolderInvitationResult.Accepted)
        assertTrue(first.await().exceptionOrNull() is CancellationException)
        assertFalse(firstResponse.isCompleted)
    }

    @Test
    fun `로그아웃하면 진행 중인 수락을 취소하고 보류한 초대를 지운다`() = runTest {
        invitationRepository.onAccept = { CompletableDeferred<Long>().await() }
        val viewModel = createViewModel()
        viewModel.setPendingInvitation("pending")
        val request = async(UnconfinedTestDispatcher(testScheduler)) {
            runCatching { viewModel.acceptSharedFolderInvitation("token") }
        }

        viewModel.clearPendingDeepLinks()

        assertTrue(request.await().exceptionOrNull() is CancellationException)
        assertEquals("", viewModel.consumePendingInvitation())
    }

    /** 수락한 토큰을 기록하고 테스트가 정한 폴더 ID를 돌려주는 [InvitationRepository]입니다. */
    private class FakeInvitationRepository : InvitationRepository {
        val acceptedTokens = mutableListOf<String>()
        var onAccept: suspend (token: String) -> Long = { FOLDER_ID }

        override suspend fun getInvitationInfo(token: String): InvitationInfo =
            error("이 테스트에서 사용하지 않는 호출입니다.")

        override suspend fun acceptInvitation(token: String): Long {
            acceptedTokens += token
            return onAccept(token)
        }
    }

    private companion object {
        /** 초대를 수락하면 참여하게 되는 폴더의 ID입니다. */
        const val FOLDER_ID = 10L
    }
}
