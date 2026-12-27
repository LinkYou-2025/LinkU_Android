package com.linku.file.presentation.deeplink

import android.net.Uri
import com.linku.file.presentation.BuildConfig

/**
 * 서버가 반환한 초대 토큰이나 초대 링크를 앱에서 공유할 HTTPS 링크로 바꿉니다.
 *
 * 만든 링크는 [BuildConfig.SERVER_HOST]의 `/open` 경로에 URL 인코딩한 `token` 쿼리를 담습니다.
 *
 * @param tokenOrLink 초대 토큰 또는 `http://`나 `https://`로 시작하고 `token` 쿼리가 있는 링크
 * @return 다른 앱으로 보낼 수 있는 초대 링크
 * @throws IllegalArgumentException 토큰이 비어 있는 경우
 */
internal fun buildInvitationLink(tokenOrLink: String): String {
    val invitationToken = extractInvitationToken(tokenOrLink)
    require(invitationToken.isNotBlank()) {
        "Invitation token must not be blank."
    }

    return Uri.Builder()
        .scheme("https")
        .authority(BuildConfig.SERVER_HOST)
        .path("open")
        .appendQueryParameter("token", invitationToken)
        .build()
        .toString()
}

/**
 * 초대 토큰만 꺼냅니다.
 *
 * @param tokenOrLink 초대 토큰 또는 초대 링크
 * @return 링크면 `token` 쿼리 값, 토큰이면 앞뒤 공백을 뺀 값. 링크에 `token` 쿼리가 없으면 빈 문자열
 */
private fun extractInvitationToken(tokenOrLink: String): String {
    val trimmed = tokenOrLink.trim()

    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        Uri.parse(trimmed).getQueryParameter("token").orEmpty()
    } else {
        trimmed
    }
}
