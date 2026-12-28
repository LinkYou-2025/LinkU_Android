package com.linku.core.domain.model.aiarticle

import com.linku.core.domain.result.AppError
import com.linku.core.domain.result.DataError

/** AI 요약을 만들지 못한 이유입니다. */
sealed interface AiArticleError : AppError {

    /** 사이트가 크롤링을 금지해 내용을 읽을 수 없음 */
    data object CrawlingProhibited : AiArticleError

    /** 웹페이지에서 본문을 찾지 못함 */
    data object ContentExtractionFailed : AiArticleError

    /** 요약을 만드는 시간이 제한을 넘음 */
    data object TimedOut : AiArticleError

    /** 서버가 요약을 만들다가 실패함 */
    data object GenerationFailed : AiArticleError

    /**
     * 요약과 관계없는 실패
     *
     * @property error 공통 오류
     */
    data class Data(val error: DataError) : AiArticleError
}
