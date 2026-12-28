package com.linku.core.navigation.key

import android.net.Uri
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher

/**
 * 초대 링크를 초대 화면의 키로 바꿉니다.
 *
 * 앱 링크(`https://<서버>/open`)와 랜딩 화면의 앱 열기 버튼이 쓰는 `linku://open`을 받습니다.
 *
 * @param uri 앱을 연 주소. 토큰이 들어 있을 수 있으므로 로그에 남기지 않음
 * @param serverHost 앱 링크로 인식할 서버 호스트. 스킴과 경로를 뺀 값
 * @return 초대 화면의 키. `token`이 없는 링크면 빈 토큰을 담고, 초대 링크가 아니면 `null`
 */
fun parseInvitationUri(uri: Uri, serverHost: String): InvitationKey? {
    val request = DeepLinkRequest(uri)

    return listOf("https://$serverHost/open", "linku://open").firstNotNullOfOrNull { address ->
        UriDeepLinkMatcher(
            uriPattern = Uri.parse("$address?token={token}"),
            serializer = InvitationKey.serializer(),
        ).match(request)?.key
    }
}
