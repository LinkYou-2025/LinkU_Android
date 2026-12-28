package com.linku.link.presentation.util

import com.linku.core.presentation.text.UiText
import com.linku.core.presentation.util.UrlValidationResult
import com.linku.link.presentation.R

/**
 * 링크 형식 검사 결과를 링크 저장 화면의 안내 문구로 변환합니다.
 *
 * @return 표시할 문구. 형식이 올바르면 `null`
 */
internal fun UrlValidationResult.toErrorText(): UiText? = when (this) {
    UrlValidationResult.MultipleLinks -> UiText.StringResource(R.string.link_save_multiple_links)
    UrlValidationResult.InvalidFormat -> UiText.StringResource(R.string.link_save_invalid_url)
    UrlValidationResult.Valid -> null
}
