package com.linku.file.domain.usecase

import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.getOrElse
import com.linku.core.domain.result.map
import com.linku.file.domain.model.AcceptedInvitation
import com.linku.file.domain.model.InvitationError
import com.linku.file.domain.repository.FolderRepository
import com.linku.file.domain.repository.InvitationRepository
import javax.inject.Inject

/**
 * 공유 폴더 초대 수락과 수락 후 공유 폴더 목록 갱신을 순차적으로 처리합니다.
 *
 * 빈 토큰은 서버에 전달하지 않고 유효하지 않은 초대로 분류합니다.
 *
 * @property invitationRepository 초대 수락 요청을 처리하는 레포지토리
 * @property folderRepository 수락 후 최신 공유 폴더 목록을 조회하는 레포지토리
 */
class AcceptSharedFolderInvitationUseCase @Inject constructor(
    private val invitationRepository: InvitationRepository,
    private val folderRepository: FolderRepository,
) {
    /**
     * 전달받은 초대 토큰으로 공유 폴더 초대를 수락하고 공유 폴더 목록을 갱신합니다.
     *
     * @param token 서버에서 발급한 공유 폴더 초대 토큰
     * @return 수락한 초대 또는 수락하지 못한 이유
     */
    suspend operator fun invoke(token: String): AppResult<AcceptedInvitation, InvitationError> {
        if (token.isBlank()) return AppResult.Failure(InvitationError.Invalid)

        return invitationRepository.acceptInvitation(token).map { folderId ->
            AcceptedInvitation(
                folderId = folderId,
                // 수락은 이미 끝났으므로 목록을 불러오지 못해도 실패로 바꾸지 않음
                sharedFolders = folderRepository.getSharedFolders().getOrElse { null },
            )
        }
    }
}
