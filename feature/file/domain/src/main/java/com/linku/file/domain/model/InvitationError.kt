package com.linku.file.domain.model

import com.linku.core.domain.result.AppError
import com.linku.core.domain.result.DataError

/** 공유폴더 초대를 조회하거나 수락하지 못한 이유입니다. */
sealed interface InvitationError : AppError {

    /** 토큰이 없거나, 만료되었거나, 직접 만든 초대여서 수락할 수 없음 */
    data object Invalid : InvitationError

    /**
     * 초대의 내용과 관계없는 실패
     *
     * @property error 공통 오류. 로그인이 필요하면 [DataError.Network.UNAUTHORIZED]
     */
    data class Data(val error: DataError) : InvitationError
}
