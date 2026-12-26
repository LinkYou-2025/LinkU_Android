package com.linku.core.designsystem.icon

import androidx.annotation.DrawableRes
import com.linku.core.designsystem.R

/** [isPasswordVisible]이 참이면 표시 중인 비밀번호의 아이콘을, 거짓이면 가려진 상태의 아이콘을 반환합니다. */
@DrawableRes
fun passwordVisibilityIconRes(isPasswordVisible: Boolean): Int =
    if (isPasswordVisible) R.drawable.ic_password_visibility_on else R.drawable.ic_password_visibility_off
