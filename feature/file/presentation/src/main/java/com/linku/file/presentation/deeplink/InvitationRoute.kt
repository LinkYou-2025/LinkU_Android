package com.linku.file.presentation.deeplink

import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.linku.core.navigation.encodeRouteArgument

/** 공유폴더 초대를 처리하는 화면의 라우트와 경로 인자 정의입니다. */
object InvitationRoute {
    /** 초대 토큰을 전달하는 인자 이름 */
    internal const val ARG_TOKEN = "token"

    /** 초대 화면의 경로 패턴. 이동에는 [create]를 사용 */
    const val PATTERN = "open?token={$ARG_TOKEN}"

    /** 랜딩 화면의 앱 열기 버튼이 사용하는 커스텀 스킴의 URI 패턴 */
    internal const val CUSTOM_SCHEME_URI_PATTERN = "linku://open?token={$ARG_TOKEN}"

    /**
     * 초대 화면으로 이동하는 경로를 만듭니다.
     *
     * @param token 공유폴더 초대 토큰
     * @return `navigate`에 전달할 경로. 토큰이 들어 있으므로 로그에 남기지 않음
     */
    fun create(token: String): String = "open?token=${encodeRouteArgument(token)}"

    /**
     * 백스택 항목이 처리 중인 초대 토큰을 읽습니다.
     *
     * @param entry 확인할 백스택 항목
     * @return 초대 토큰. 초대 화면이 아니거나 토큰이 없으면 `null`
     */
    fun tokenOf(entry: NavBackStackEntry): String? = entry
        .takeIf { it.destination.route == PATTERN }
        ?.arguments
        ?.getString(ARG_TOKEN)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
}

/** 딥링크 호스트에 허용하는 DNS 호스트 문자 형식입니다. */
private val DEEP_LINK_HOST_PATTERN = Regex("^[A-Za-z0-9.-]+$")

/**
 * 초대 화면이 받는 토큰 인자를 정의합니다.
 *
 * 토큰이 빠진 링크로도 화면에 들어와 유효하지 않은 초대로 안내할 수 있도록 기본값을 빈 문자열로 둡니다.
 *
 * @return 문자열 타입이고 `null`을 받지 않으며 기본값이 빈 문자열인 인자
 */
internal fun invitationTokenArgument(): NamedNavArgument =
    navArgument(InvitationRoute.ARG_TOKEN) {
        type = NavType.StringType
        nullable = false
        defaultValue = ""
    }

/**
 * 딥링크 전용 호스트와 초대 토큰 인자를 조합해 HTTPS `/open` URI 패턴을 생성합니다.
 *
 * API 주소와 독립적으로 관리하는 `SERVER_HOST` 값만 받으며, 스킴이나 경로가 섞인 설정은
 * 허용하지 않습니다.
 *
 * @param deepLinkHost 딥링크에 사용할 스킴 없는 호스트
 * @return HTTPS 스킴과 `/open` 경로를 포함한 딥링크 URI 패턴
 * @throws IllegalArgumentException 호스트가 비어 있거나 DNS 호스트 이외의 형식인 경우
 */
internal fun openDeepLinkUriPattern(deepLinkHost: String): String {
    val normalizedHost = deepLinkHost.trim()
    require(normalizedHost.isNotBlank()) { "Deep link host must not be blank." }
    require(DEEP_LINK_HOST_PATTERN.matches(normalizedHost)) {
        "Deep link host must not contain a scheme, port, path, query, or fragment."
    }

    return "https://$normalizedHost/open?token={${InvitationRoute.ARG_TOKEN}}"
}
