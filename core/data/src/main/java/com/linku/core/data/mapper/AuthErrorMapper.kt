package com.linku.core.data.mapper

import com.linku.core.data.network.ApiFailure
import com.linku.core.domain.model.auth.EmailCodeError
import com.linku.core.domain.model.auth.EmailVerifyError
import com.linku.core.domain.model.auth.LoginError
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.domain.model.auth.PasswordResetError
import com.linku.core.domain.model.auth.SignUpError
import com.linku.core.domain.result.DataError

/** 닉네임 확인과 프로필 저장의 실패를 바꿉니다. */
internal fun ApiFailure.toNicknameError(): NicknameError = when (serverCode) {
    "USERS4091" -> NicknameError.Duplicated
    else -> NicknameError.Data(reason)
}

/** 인증 코드 전송의 실패를 바꿉니다. */
internal fun ApiFailure.toEmailCodeError(): EmailCodeError {
    socialProviders()?.let { return EmailCodeError.SocialAccount(it) }
    return when (serverCode) {
        "USERS4092" -> EmailCodeError.AlreadyRegistered
        else -> EmailCodeError.Data(reason)
    }
}

/** 인증 코드 확인의 실패를 바꿉니다. */
internal fun ApiFailure.toEmailVerifyError(): EmailVerifyError = when (serverCode) {
    "USERS4004" -> EmailVerifyError.Expired
    "USERS4011" -> EmailVerifyError.Mismatch
    else -> EmailVerifyError.Data(reason)
}

/** 비밀번호 재설정 메일 전송의 실패를 바꿉니다. */
internal fun ApiFailure.toPasswordResetError(): PasswordResetError {
    socialProviders()?.let { return PasswordResetError.SocialAccount(it) }
    return when (serverCode) {
        "USERS4041" -> PasswordResetError.NotRegistered
        else -> PasswordResetError.Data(reason)
    }
}

/** 이메일 로그인의 실패를 바꿉니다. */
internal fun ApiFailure.toLoginError(): LoginError = when {
    serverCode == "USERS4012" -> LoginError.InvalidCredentials
    serverCode == "USERS4042" -> LoginError.Inactive
    // 아직 세션이 없으므로 인증 실패는 만료가 아니라 잘못 입력한 계정을 뜻함
    reason == DataError.Network.UNAUTHORIZED -> LoginError.InvalidCredentials
    else -> LoginError.Data(reason)
}

/** 이메일 가입과 소셜 가입의 실패를 바꿉니다. */
internal fun ApiFailure.toSignUpError(): SignUpError = when (serverCode) {
    "USERS4001", "USERS4092", "USERS4093", "USERS4094", "USERS4095" -> SignUpError.DuplicateEmail
    "USERS4091" -> SignUpError.DuplicateNickname
    else -> SignUpError.Data(reason)
}

/** 이미 소셜 로그인으로 가입한 이메일이면 가입에 사용한 공급자를, 아니면 `null`을 반환합니다. */
private fun ApiFailure.socialProviders(): List<LoginType>? = when (serverCode) {
    "USERS4093" -> listOf(LoginType.GOOGLE)
    "USERS4094" -> listOf(LoginType.KAKAO)
    "USERS4095" -> listOf(LoginType.KAKAO, LoginType.GOOGLE)
    else -> null
}
