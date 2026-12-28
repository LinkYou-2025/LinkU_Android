package com.linku.file.domain.usecase

import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.file.domain.model.AcceptedInvitation
import com.linku.file.domain.model.InvitationError
import com.linku.file.domain.model.InvitationInfo
import com.linku.file.domain.model.SharedFolderInfo
import com.linku.file.domain.repository.FakeFolderRepository
import com.linku.file.domain.repository.InvitationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [AcceptSharedFolderInvitationUseCase]의 초대 수락 단계와 후속 목록 갱신 단계별 결과 계약을 검증합니다.
 */
class AcceptSharedFolderInvitationUseCaseTest {

    private val invitationRepository = FakeInvitationRepository()
    private val folderRepository = FakeFolderRepository()
    private val useCase = AcceptSharedFolderInvitationUseCase(
        invitationRepository = invitationRepository,
        folderRepository = folderRepository,
    )

    /** 초대 수락과 목록 갱신이 모두 성공하면 최신 공유 폴더를 포함한 성공 결과를 반환하는지 검증합니다. */
    @Test
    fun `accept success returns refreshed shared folders`() = runTest {
        val sharedFolders = listOf(
            SharedFolderInfo(
                userId = 1L,
                nickname = "tester",
                folders = emptyList(),
            )
        )
        folderRepository.onGetSharedFolders = { AppResult.Success(sharedFolders) }

        val result = useCase("invitation-token")

        assertEquals(AppResult.Success(AcceptedInvitation(FOLDER_ID, sharedFolders)), result)
    }

    /** 수락 후 목록 갱신 실패가 이미 완료된 초대 수락을 무효화하지 않는지 검증합니다. */
    @Test
    fun `refresh failure after accept is not treated as invalid invitation`() = runTest {
        folderRepository.onGetSharedFolders = { AppResult.Failure(DataError.Network.NO_INTERNET) }

        val result = useCase("invitation-token")

        assertEquals(AppResult.Success(AcceptedInvitation(FOLDER_ID, sharedFolders = null)), result)
    }

    /** 수락하지 못하면 이유를 그대로 반환하고 목록을 갱신하지 않는지 검증합니다. */
    @Test
    fun `accept failure returns its reason without refreshing shared folders`() = runTest {
        val reasons = listOf(
            InvitationError.Invalid,
            InvitationError.Data(DataError.Network.UNAUTHORIZED),
            InvitationError.Data(DataError.Network.NO_INTERNET),
        )

        reasons.forEach { reason ->
            invitationRepository.onAccept = { AppResult.Failure(reason) }

            assertEquals(AppResult.Failure(reason), useCase("invitation-token"))
        }
        assertTrue(folderRepository.calls.isEmpty())
    }

    /** 공백 토큰은 어떤 Repository에도 전달하지 않고 유효하지 않은 초대로 처리하는지 검증합니다. */
    @Test
    fun `blank token does not call repositories`() = runTest {
        val result = useCase(" \t ")

        assertEquals(AppResult.Failure(InvitationError.Invalid), result)
        assertTrue(invitationRepository.acceptedTokens.isEmpty())
        assertTrue(folderRepository.calls.isEmpty())
    }

    /** 초대 수락 중 발생한 취소 예외를 결과로 바꾸지 않고 동일한 인스턴스로 전파하는지 검증합니다. */
    @Test
    fun `accept cancellation is propagated`() = runTest {
        val cancellation = CancellationException("accept cancelled")
        invitationRepository.onAccept = { throw cancellation }

        val thrown = runCatching { useCase("invitation-token") }.exceptionOrNull()

        assertSame(cancellation, thrown)
    }

    /** 공유 폴더 목록 갱신 중 발생한 취소 예외를 부분 성공 결과로 바꾸지 않고 전파하는지 검증합니다. */
    @Test
    fun `refresh cancellation is propagated`() = runTest {
        val cancellation = CancellationException("refresh cancelled")
        folderRepository.onGetSharedFolders = { throw cancellation }

        val thrown = runCatching { useCase("invitation-token") }.exceptionOrNull()

        assertSame(cancellation, thrown)
    }

    /** 수락한 토큰을 기록하고 테스트가 정한 결과를 돌려주는 [InvitationRepository] 대역입니다. */
    private class FakeInvitationRepository : InvitationRepository {
        val acceptedTokens = mutableListOf<String>()
        var onAccept: suspend () -> AppResult<Long, InvitationError> = { AppResult.Success(FOLDER_ID) }

        override suspend fun getInvitationInfo(token: String): AppResult<InvitationInfo, InvitationError> =
            error("이 테스트에서 사용하지 않는 호출입니다.")

        override suspend fun acceptInvitation(token: String): AppResult<Long, InvitationError> {
            acceptedTokens += token
            return onAccept()
        }
    }

    private companion object {
        /** 초대를 수락하면 참여하게 되는 폴더의 ID입니다. */
        const val FOLDER_ID = 10L
    }
}
