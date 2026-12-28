package com.linku.core.domain.model.link

import com.linku.core.domain.result.AppError
import com.linku.core.domain.result.DataError

/** 링크를 저장하지 못한 이유입니다. 저장하기 전의 확인과 저장에서 함께 씁니다. */
sealed interface SaveLinkError : AppError {

    /** 서버가 저장을 지원하지 않는 영상 링크 */
    data object VideoNotAllowed : SaveLinkError

    /** 형식은 맞지만 서버가 유효하지 않다고 답한 링크 */
    data object InvalidUrl : SaveLinkError

    /**
     * 링크의 내용과 관계없는 실패
     *
     * @property error 공통 오류
     */
    data class Data(val error: DataError) : SaveLinkError
}
