package com.linku.file.data.implementation.repository

import com.linku.core.data.network.requireResult
import com.linku.core.data.network.safeApiCall
import com.linku.core.domain.result.AppResult
import com.linku.file.data.mapper.toInvitationError
import com.linku.file.domain.model.InvitationError
import com.linku.file.domain.model.InvitationInfo
import com.linku.file.domain.repository.InvitationRepository
import com.linku.file.data.api.InvitationApi
import com.linku.file.data.mapper.toDomain
import javax.inject.Inject

/**
 * 서버 API를 통해 공유 폴더 초대 정보를 조회하고 초대 수락 요청을 처리하는 저장소 구현체입니다.
 *
 * 초대 토큰은 공유 폴더 접근에 사용되는 민감 정보이므로 원문을 로그에 남기지 않습니다.
 *
 * @property invitationApi 공유 폴더 초대 조회 및 수락 API를 제공하는 서버 인터페이스
 */
class InvitationRepositoryImpl @Inject constructor(
    private val invitationApi: InvitationApi
) : InvitationRepository {

    /**
     * 초대 토큰에 해당하는 공유 폴더 초대 정보를 조회합니다.
     *
     * @param token 서버에서 발급한 공유 폴더 초대 토큰
     * @return 초대 정보 또는 조회하지 못한 이유
     */
    override suspend fun getInvitationInfo(
        token: String,
    ): AppResult<InvitationInfo, InvitationError> = safeApiCall(toError = { it.toInvitationError() }) {
        invitationApi.getInvitationInfo(token).requireResult().toDomain()
    }

    /**
     * 초대 토큰을 사용하여 공유 폴더 초대를 수락합니다.
     *
     * @param token 수락할 공유 폴더의 초대 토큰
     * @return 수락한 공유 폴더의 식별자 또는 수락하지 못한 이유
     */
    override suspend fun acceptInvitation(token: String): AppResult<Long, InvitationError> =
        safeApiCall(toError = { it.toInvitationError() }) {
            invitationApi.acceptInvitation(token).requireResult()
        }
}
