package com.linku.core.presentation.text

import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.presentation.R

/**
 * 닉네임을 저장하지 못한 이유를 안내 문구로 바꿉니다. 회원가입과 프로필 수정에서 함께 씁니다.
 *
 * @return 실패의 원인을 알리는 문구
 */
fun NicknameError.toUiText(): UiText = when (this) {
    NicknameError.Duplicated -> UiText.StringResource(R.string.common_error_nickname_duplicated)
    is NicknameError.Data -> error.toUiText()
}
