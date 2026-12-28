package com.linku.core.data.mapper

import com.linku.core.data.network.ApiFailure
import com.linku.core.domain.model.aiarticle.AiArticleError
import com.linku.core.domain.model.link.SaveLinkError
import com.linku.core.domain.result.DataError

/** 링크 확인과 저장의 실패를 바꿉니다. */
internal fun ApiFailure.toSaveLinkError(): SaveLinkError = when (serverCode) {
    "LINKU4001" -> SaveLinkError.VideoNotAllowed
    "LINKU4002" -> SaveLinkError.InvalidUrl
    else -> SaveLinkError.Data(reason)
}

/** AI 요약 조회의 실패를 바꿉니다. */
internal fun ApiFailure.toAiArticleError(): AiArticleError = when (serverCode) {
    "CRAWLER5002" -> AiArticleError.CrawlingProhibited
    "CRAWLER5001" -> AiArticleError.ContentExtractionFailed
    "GEMINI5041" -> AiArticleError.TimedOut
    "OPENAI5001", "OPENAI5002", "AIARTICLE500", "GEMINI5021", "GEMINI5022" ->
        AiArticleError.GenerationFailed

    // 요약 전용 코드가 없는 실패도 요약에 맞는 안내가 있으면 그쪽으로 분류
    else -> when (reason) {
        DataError.Network.TIMEOUT -> AiArticleError.TimedOut
        DataError.Network.SERVER_ERROR -> AiArticleError.GenerationFailed
        else -> AiArticleError.Data(reason)
    }
}
