package com.linku.login.presentation.error

import com.linku.core.domain.model.auth.LoginError
import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.domain.model.auth.SignUpError
import com.linku.core.presentation.text.UiText
import com.linku.core.presentation.text.toUiText
import com.linku.login.presentation.R

/**
 * 이메일로 로그인하지 못한 이유를 안내 문구로 바꿉니다.
 *
 * @return 로그인 버튼 위에 표시할 문구
 */
internal fun LoginError.toUiText(): UiText = when (this) {
    LoginError.InvalidCredentials -> UiText.StringResource(R.string.login_invalid_credentials)
    LoginError.Inactive -> UiText.StringResource(R.string.login_inactive_account)
    is LoginError.Data -> error.toUiText()
}

/**
 * 이메일이나 소셜 계정으로 가입하지 못한 이유를 안내 문구로 바꿉니다.
 *
 * @return 가입을 요청한 화면에 토스트로 표시할 문구
 */
internal fun SignUpError.toUiText(): UiText = when (this) {
    SignUpError.DuplicateEmail -> UiText.StringResource(R.string.login_email_already_registered)
    SignUpError.DuplicateNickname -> NicknameError.Duplicated.toUiText()
    is SignUpError.Data -> error.toUiText()
}
