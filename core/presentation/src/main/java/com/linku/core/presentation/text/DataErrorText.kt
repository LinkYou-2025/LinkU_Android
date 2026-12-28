package com.linku.core.presentation.text

import com.linku.core.domain.result.DataError
import com.linku.core.presentation.R

/**
 * 공통 오류를 사용자에게 안내할 문구로 바꿉니다. 화면에 전용 문구가 없을 때 사용합니다.
 *
 * @return 실패의 원인을 알리는 문구
 */
fun DataError.toUiText(): UiText = UiText.StringResource(
    when (this) {
        DataError.Network.NO_INTERNET -> R.string.common_error_no_internet
        DataError.Network.TIMEOUT -> R.string.common_error_timeout
        DataError.Network.UNAUTHORIZED -> R.string.common_error_unauthorized
        DataError.Network.TOO_MANY_REQUESTS -> R.string.common_error_too_many_requests
        DataError.Network.SERVER_ERROR -> R.string.common_error_server
        DataError.Network.REJECTED,
        DataError.Network.UNKNOWN,
        DataError.Local.UNKNOWN,
        -> R.string.common_error_unknown
    }
)
