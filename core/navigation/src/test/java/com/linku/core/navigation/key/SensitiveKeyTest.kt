package com.linku.core.navigation.key

import com.linku.core.domain.model.auth.LoginType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** 토큰이 든 키를 문자열로 바꿔도 토큰이 드러나지 않는지 검증합니다. */
class SensitiveKeyTest {

    @Test
    fun `초대 키를 문자열로 바꿔도 토큰이 드러나지 않는다`() {
        assertFalse(TOKEN in InvitationKey(TOKEN).toString())
    }

    @Test
    fun `소셜 약관 키를 문자열로 바꿔도 토큰이 드러나지 않는다`() {
        assertFalse(TOKEN in SocialTermsKey(TOKEN, LoginType.KAKAO).toString())
    }

    @Test
    fun `같은 초대 링크를 다시 열면 다른 화면으로 구분된다`() {
        assertNotEquals(InvitationKey(TOKEN).toString(), InvitationKey(TOKEN).toString())
    }

    private companion object {
        const val TOKEN = "secret-token"
    }
}
