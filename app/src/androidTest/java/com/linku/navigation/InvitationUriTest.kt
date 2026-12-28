package com.linku.navigation

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.navigation.key.parseInvitationUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** 앱을 연 주소에서 초대 토큰을 꺼내는지 검증합니다. */
@RunWith(AndroidJUnit4::class)
class InvitationUriTest {

    @Test
    fun 두_초대_주소에서_토큰을_꺼낸다() {
        assertEquals(TOKEN, tokenOf("https://$HOST/open?token=$TOKEN"))
        assertEquals(TOKEN, tokenOf("linku://open?token=$TOKEN"))
    }

    @Test
    fun 인코딩된_토큰은_원래_값으로_읽는다() {
        assertEquals("a+b/c=d&e f#한글", tokenOf("https://$HOST/open?token=a%2Bb%2Fc%3Dd%26e%20f%23%ED%95%9C%EA%B8%80"))
    }

    @Test
    fun 함께_붙은_다른_값은_무시한다() {
        assertEquals(TOKEN, tokenOf("https://$HOST/open?utm_source=kakao&token=$TOKEN"))
    }

    @Test
    fun 토큰이_없는_초대_주소는_빈_토큰으로_읽어_유효하지_않은_초대로_안내한다() {
        assertEquals("", tokenOf("https://$HOST/open"))
        assertEquals("", tokenOf("linku://open"))
        assertEquals("", tokenOf("linku://open?token="))
    }

    @Test
    fun 초대_주소가_아니면_열지_않는다() {
        listOf(
            "https://other.example.com/open?token=$TOKEN",
            "https://$HOST/login?token=$TOKEN",
            "http://$HOST/open?token=$TOKEN",
            "linku://login?token=$TOKEN",
        ).forEach { address -> assertNull(address, parse(address)) }
    }

    private fun parse(address: String) = parseInvitationUri(Uri.parse(address), HOST)

    private fun tokenOf(address: String): String? = parse(address)?.token

    private companion object {
        const val HOST = "linku.example.com"
        const val TOKEN = "abc123"
    }
}
