package com.linku.file.presentation.deeplink

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.file.presentation.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/** 서버가 준 토큰이나 링크로 앱에서 공유할 초대 링크를 만드는지 검증합니다. */
@RunWith(AndroidJUnit4::class)
class InvitationLinkTest {
    @Test
    fun 토큰으로_앱의_초대_링크를_만든다() {
        assertEquals(
            "https://${BuildConfig.SERVER_HOST}/open?token=abc123",
            buildInvitationLink("abc123"),
        )
    }

    @Test
    fun 토큰_앞뒤의_공백은_링크에_넣지_않는다() {
        assertEquals(buildInvitationLink("abc123"), buildInvitationLink("  abc123\n"))
    }

    @Test
    fun 전체_링크를_받으면_토큰만_꺼내_앱의_초대_링크로_바꾼다() {
        val expected = buildInvitationLink("abc123")

        assertEquals(expected, buildInvitationLink("https://example.com/invite?from=server&token=abc123"))
        assertEquals(expected, buildInvitationLink("http://example.com/invite?token=abc123"))
    }

    @Test
    fun 토큰이_비어_있으면_링크를_만들지_않는다() {
        listOf(
            "",
            "   ",
            "https://example.com/invite",
            "https://example.com/invite?token=",
        ).forEach { tokenOrLink ->
            assertThrows(IllegalArgumentException::class.java) { buildInvitationLink(tokenOrLink) }
        }
    }

    @Test
    fun 인코딩이_필요한_토큰은_링크에서_다시_읽어도_같다() {
        val token = "a+b/c=d&e f#한글"

        val link = buildInvitationLink(token)

        assertEquals(
            "https://${BuildConfig.SERVER_HOST}/open?token=a%2Bb%2Fc%3Dd%26e%20f%23%ED%95%9C%EA%B8%80",
            link,
        )
        assertEquals(token, Uri.parse(link).getQueryParameter("token"))
    }

    @Test
    fun 전체_링크의_인코딩된_토큰을_두_번_인코딩하지_않는다() {
        assertEquals(
            buildInvitationLink("a+b/c="),
            buildInvitationLink("https://example.com/invite?token=a%2Bb%2Fc%3D"),
        )
    }
}
