package com.linku.link.presentation.util

import com.linku.core.domain.model.aiarticle.AiArticleError
import com.linku.core.domain.model.link.SaveLinkError
import com.linku.core.domain.result.DataError
import com.linku.core.presentation.text.UiText
import com.linku.core.presentation.text.toUiText
import com.linku.link.presentation.R
import androidx.annotation.StringRes

/**
 * 링크를 저장하지 못한 이유를 안내 문구로 바꿉니다.
 *
 * @return 링크 저장 화면에 토스트로 표시할 문구
 */
internal fun SaveLinkError.toUiText(): UiText = when (this) {
    SaveLinkError.VideoNotAllowed -> UiText.StringResource(R.string.link_save_video_not_allowed)
    SaveLinkError.InvalidUrl -> UiText.StringResource(R.string.link_save_invalid_url)
    is SaveLinkError.Data -> error.toUiTextOr(R.string.link_save_failed)
}

/**
 * AI 요약을 만들지 못한 이유를 안내 문구로 바꿉니다.
 *
 * @return 링크 상세 화면에 토스트로 표시할 문구
 */
internal fun AiArticleError.toUiText(): UiText = when (this) {
    AiArticleError.CrawlingProhibited ->
        UiText.StringResource(R.string.link_ai_article_crawling_prohibited)
    AiArticleError.ContentExtractionFailed ->
        UiText.StringResource(R.string.link_ai_article_extraction_failed)
    AiArticleError.TimedOut -> UiText.StringResource(R.string.link_ai_article_timed_out)
    AiArticleError.GenerationFailed ->
        UiText.StringResource(R.string.link_ai_article_generation_failed)
    is AiArticleError.Data -> error.toUiTextOr(R.string.link_ai_article_load_failed)
}

/**
 * 원인을 알 수 있는 실패는 공통 문구로, 알 수 없는 실패는 요청에 맞는 문구로 바꿉니다.
 *
 * @param fallbackRes 원인을 알 수 없을 때 표시할 문구의 리소스 ID
 */
private fun DataError.toUiTextOr(@StringRes fallbackRes: Int): UiText = when (this) {
    DataError.Network.REJECTED,
    DataError.Network.UNKNOWN,
    DataError.Local.UNKNOWN,
    -> UiText.StringResource(fallbackRes)

    else -> toUiText()
}
