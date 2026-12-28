package com.linku.core.data.mapper

import com.linku.core.data.network.ApiFailure
import com.linku.core.domain.model.aiarticle.AiArticleError
import com.linku.core.domain.model.auth.EmailCodeError
import com.linku.core.domain.model.auth.EmailVerifyError
import com.linku.core.domain.model.auth.LoginError
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.domain.model.auth.PasswordResetError
import com.linku.core.domain.model.auth.SignUpError
import com.linku.core.domain.model.link.SaveLinkError
import com.linku.core.domain.result.DataError
import org.junit.Assert.assertEquals
import org.junit.Test

/** 서버 코드를 기능별 오류로 바꾸고, 고유한 뜻이 없는 실패는 공통 오류로 남기는지 검증합니다. */
class ErrorMapperTest {

    @Test
    fun `이미 쓰는 닉네임만 중복으로 바꾼다`() {
        assertEquals(NicknameError.Duplicated, failure("USERS4091").toNicknameError())
        assertEquals(NicknameError.Data(DataError.Network.REJECTED), failure("USERS4041").toNicknameError())
    }

    @Test
    fun `인증 코드를 보낼 수 없는 이메일은 가입한 방법을 알린다`() {
        assertEquals(EmailCodeError.AlreadyRegistered, failure("USERS4092").toEmailCodeError())
        SOCIAL_ACCOUNTS.forEach { (code, providers) ->
            assertEquals(code, EmailCodeError.SocialAccount(providers), failure(code).toEmailCodeError())
        }
        assertEquals(EmailCodeError.Data(DataError.Network.REJECTED), failure("USERS4000").toEmailCodeError())
    }

    @Test
    fun `인증 코드 확인은 만료와 불일치를 나눈다`() {
        assertEquals(EmailVerifyError.Expired, failure("USERS4004").toEmailVerifyError())
        assertEquals(EmailVerifyError.Mismatch, failure("USERS4011").toEmailVerifyError())
        assertEquals(
            EmailVerifyError.Data(DataError.Network.TIMEOUT),
            failure(code = null, DataError.Network.TIMEOUT).toEmailVerifyError(),
        )
    }

    @Test
    fun `비밀번호 재설정은 가입하지 않은 이메일과 소셜 계정을 나눈다`() {
        assertEquals(PasswordResetError.NotRegistered, failure("USERS4041").toPasswordResetError())
        SOCIAL_ACCOUNTS.forEach { (code, providers) ->
            assertEquals(code, PasswordResetError.SocialAccount(providers), failure(code).toPasswordResetError())
        }
        assertEquals(
            PasswordResetError.Data(DataError.Network.REJECTED),
            failure("USERS4000").toPasswordResetError(),
        )
    }

    @Test
    fun `로그인의 인증 실패는 만료가 아니라 잘못 입력한 계정으로 바꾼다`() {
        assertEquals(LoginError.InvalidCredentials, failure("USERS4012").toLoginError())
        assertEquals(
            LoginError.InvalidCredentials,
            failure("AUTH4001", DataError.Network.UNAUTHORIZED).toLoginError(),
        )
        assertEquals(LoginError.Inactive, failure("USERS4042").toLoginError())
        assertEquals(LoginError.Data(DataError.Network.REJECTED), failure("USERS4041").toLoginError())
    }

    @Test
    fun `가입은 이미 쓰는 이메일과 닉네임을 나눈다`() {
        listOf("USERS4001", "USERS4092", "USERS4093", "USERS4094", "USERS4095").forEach { code ->
            assertEquals(code, SignUpError.DuplicateEmail, failure(code).toSignUpError())
        }
        assertEquals(SignUpError.DuplicateNickname, failure("USERS4091").toSignUpError())
        assertEquals(SignUpError.Data(DataError.Network.REJECTED), failure("USERS4000").toSignUpError())
    }

    @Test
    fun `링크 저장은 영상 링크와 잘못된 주소를 나눈다`() {
        assertEquals(SaveLinkError.VideoNotAllowed, failure("LINKU4001").toSaveLinkError())
        assertEquals(SaveLinkError.InvalidUrl, failure("LINKU4002").toSaveLinkError())
        assertEquals(
            SaveLinkError.Data(DataError.Network.UNKNOWN),
            failure("LINKU4041", DataError.Network.UNKNOWN).toSaveLinkError(),
        )
    }

    @Test
    fun `AI 요약은 원인별로 나누고 시간 초과와 서버 오류도 요약의 실패로 바꾼다`() {
        assertEquals(AiArticleError.CrawlingProhibited, failure("CRAWLER5002").toAiArticleError())
        assertEquals(AiArticleError.ContentExtractionFailed, failure("CRAWLER5001").toAiArticleError())
        assertEquals(AiArticleError.TimedOut, failure("GEMINI5041").toAiArticleError())
        listOf("OPENAI5001", "OPENAI5002", "AIARTICLE500", "GEMINI5021", "GEMINI5022").forEach { code ->
            assertEquals(code, AiArticleError.GenerationFailed, failure(code).toAiArticleError())
        }

        assertEquals(
            AiArticleError.TimedOut,
            failure(code = null, DataError.Network.TIMEOUT).toAiArticleError(),
        )
        assertEquals(
            AiArticleError.GenerationFailed,
            failure("COMMON500", DataError.Network.SERVER_ERROR).toAiArticleError(),
        )
        assertEquals(
            AiArticleError.Data(DataError.Network.NO_INTERNET),
            failure(code = null, DataError.Network.NO_INTERNET).toAiArticleError(),
        )
    }

    private fun failure(code: String?, reason: DataError.Network = DataError.Network.REJECTED) =
        ApiFailure(reason, code)

    private companion object {
        /** 소셜 계정으로 이미 가입했다는 코드와 그 공급자입니다. */
        val SOCIAL_ACCOUNTS = mapOf(
            "USERS4093" to listOf(LoginType.GOOGLE),
            "USERS4094" to listOf(LoginType.KAKAO),
            "USERS4095" to listOf(LoginType.KAKAO, LoginType.GOOGLE),
        )
    }
}
