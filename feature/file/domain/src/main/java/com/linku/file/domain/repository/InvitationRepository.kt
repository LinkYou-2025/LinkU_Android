package com.linku.file.domain.repository

import com.linku.file.domain.model.InvitationInfo

interface InvitationRepository {
    suspend fun getInvitationInfo(token: String): InvitationInfo

    suspend fun acceptInvitation(token: String): Long
}
