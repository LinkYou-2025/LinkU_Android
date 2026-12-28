package com.linku.file.presentation.deeplink

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

/** 딥링크 URI 생성 규칙 검증에 사용하는 테스트 전용 호스트입니다. */
private const val TEST_DEEP_LINK_HOST = "deeplink.example"

/** 초대 화면의 경로, 토큰 인자와 외부 URI 패턴의 계약을 검증합니다. */
class InvitationRouteTest {

    @Test
    fun `토큰의 특수 문자와 공백은 경로를 깨지 않게 인코딩한다`() {
        assertEquals("open?token=a%26b%3Dc%2Bd%20e", InvitationRoute.create("a&b=c+d e"))
    }

    /** 토큰 인자가 non-null 계약과 빈 문자열 기본값을 함께 갖는지 검증합니다. */
    @Test
    fun `token argument is non-null and defaults to empty string`() {
        val namedArgument = invitationTokenArgument()

        assertEquals(InvitationRoute.ARG_TOKEN, namedArgument.name)
        assertFalse(namedArgument.argument.isNullable)
        assertEquals("", namedArgument.argument.defaultValue)
    }

    /** 라우트와 외부 URI 패턴이 동일한 토큰 쿼리 이름을 사용하는지 검증합니다. */
    @Test
    fun `route pattern uses only token query`() {
        assertEquals("open?token={token}", InvitationRoute.PATTERN)
        assertEquals(
            "https://linku.example/open?token={token}",
            openDeepLinkUriPattern("linku.example")
        )
        assertEquals(
            "linku://open?token={token}",
            InvitationRoute.CUSTOM_SCHEME_URI_PATTERN,
        )
    }

    /** 호스트 앞뒤 공백은 제거하되 딥링크 주소의 호스트 값은 보존하는지 검증합니다. */
    @Test
    fun `deep link host is trimmed`() {
        assertEquals(
            "https://$TEST_DEEP_LINK_HOST/open?token={token}",
            openDeepLinkUriPattern("  $TEST_DEEP_LINK_HOST  "),
        )
    }

    /** API 주소처럼 스킴이 포함된 값은 딥링크 호스트 계약에서 거부하는지 검증합니다. */
    @Test
    fun `deep link host rejects scheme`() {
        assertThrows(IllegalArgumentException::class.java) {
            openDeepLinkUriPattern("https://$TEST_DEEP_LINK_HOST")
        }
    }

    /** 경로가 포함된 값은 딥링크 호스트 계약에서 거부하는지 검증합니다. */
    @Test
    fun `deep link host rejects path`() {
        assertThrows(IllegalArgumentException::class.java) {
            openDeepLinkUriPattern("$TEST_DEEP_LINK_HOST/open")
        }
    }
}
