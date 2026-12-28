package com.linku.core.domain.model.auth

import com.linku.core.domain.result.AppError
import com.linku.core.domain.result.DataError

/** 닉네임을 확인하거나 저장하지 못한 이유입니다. 회원가입과 프로필 수정에서 함께 씁니다. */
sealed interface NicknameError : AppError {

    /** 다른 사용자가 이미 쓰는 닉네임 */
    data object Duplicated : NicknameError

    /**
     * 닉네임과 관계없는 실패
     *
     * @property error 공통 오류
     */
    data class Data(val error: DataError) : NicknameError
}

/** 회원가입의 이메일 인증 코드를 보내지 못한 이유입니다. */
sealed interface EmailCodeError : AppError {

    /** 이메일로 이미 가입한 계정 */
    data object AlreadyRegistered : EmailCodeError

    /**
     * 소셜 로그인으로 이미 가입한 계정
     *
     * @property providers 가입에 사용한 소셜 공급자. 둘 다 사용했으면 2개
     */
    data class SocialAccount(val providers: List<LoginType>) : EmailCodeError

    /**
     * 이메일과 관계없는 실패
     *
     * @property error 공통 오류
     */
    data class Data(val error: DataError) : EmailCodeError
}

/** 이메일 인증 코드를 확인하지 못한 이유입니다. */
sealed interface EmailVerifyError : AppError {

    /** 유효 시간이 지난 코드 */
    data object Expired : EmailVerifyError

    /** 보낸 코드와 다른 코드 */
    data object Mismatch : EmailVerifyError

    /**
     * 코드와 관계없는 실패
     *
     * @property error 공통 오류
     */
    data class Data(val error: DataError) : EmailVerifyError
}

/** 비밀번호 재설정 메일을 보내지 못한 이유입니다. */
sealed interface PasswordResetError : AppError {

    /** 가입하지 않은 이메일 */
    data object NotRegistered : PasswordResetError

    /**
     * 비밀번호가 없는 소셜 계정
     *
     * @property providers 가입에 사용한 소셜 공급자. 둘 다 사용했으면 2개
     */
    data class SocialAccount(val providers: List<LoginType>) : PasswordResetError

    /**
     * 이메일과 관계없는 실패
     *
     * @property error 공통 오류
     */
    data class Data(val error: DataError) : PasswordResetError
}

/** 이메일로 로그인하지 못한 이유입니다. */
sealed interface LoginError : AppError {

    /** 이메일이나 비밀번호가 맞지 않음 */
    data object InvalidCredentials : LoginError

    /** 비활성화된 계정 */
    data object Inactive : LoginError

    /**
     * 계정과 관계없는 실패
     *
     * @property error 공통 오류. 로그인 세션을 기기에 저장하지 못한 경우를 포함
     */
    data class Data(val error: DataError) : LoginError
}

/** 이메일이나 소셜 계정으로 가입하지 못한 이유입니다. */
sealed interface SignUpError : AppError {

    /** 가입하는 사이 다른 계정이 먼저 사용한 이메일 */
    data object DuplicateEmail : SignUpError

    /** 가입하는 사이 다른 사용자가 먼저 사용한 닉네임 */
    data object DuplicateNickname : SignUpError

    /**
     * 중복과 관계없는 실패
     *
     * @property error 공통 오류. 로그인 세션을 기기에 저장하지 못한 경우를 포함
     */
    data class Data(val error: DataError) : SignUpError
}
