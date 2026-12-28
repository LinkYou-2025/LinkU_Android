package com.linku.file.domain.repository

import com.linku.core.domain.result.AppResult
import com.linku.file.domain.model.InvitationError
import com.linku.file.domain.model.InvitationInfo

interface InvitationRepository {
    suspend fun getInvitationInfo(token: String): AppResult<InvitationInfo, InvitationError>

    suspend fun acceptInvitation(token: String): AppResult<Long, InvitationError>
}
