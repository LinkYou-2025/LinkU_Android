package com.linku.core.designsystem.mapping

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.designsystem.R
import com.linku.core.designsystem.theme.color.ThemeColorScheme
import com.linku.core.designsystem.util.scaler

/** 로그인 방식별 색과 로고입니다. 이메일 버튼은 아이콘과 아이콘 여백을 모두 생략합니다. */
class SocialLoginButtonStyle internal constructor(
    val backgroundColor: Color,
    val textColor: Color,
    val border: BorderStroke?,
    @get:DrawableRes val iconRes: Int? = null,
    val iconSize: DpSize = DpSize.Unspecified,
) {
    companion object {
        val shape = RoundedCornerShape(18.dp)
        val maxWidth: Dp @Composable get() = 372.scaler
        val padding: PaddingValues
            @Composable get() = PaddingValues(horizontal = 18.scaler, vertical = 19.scaler)
        val iconSpacing: Dp @Composable get() = 8.scaler

        /** 버튼이 놓인 위치의 텍스트 스타일을 상속하되 이 버튼은 시스템 기본 글꼴을 유지합니다. */
        val labelStyle: TextStyle
            @Composable get() = LocalTextStyle.current.copy(
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Default,
            )
    }
}

/** 현재 시안 배율로 아이콘 크기를 계산합니다. [LoginType.NONE]에는 버튼 규격이 없습니다. */
@Composable
fun LoginType.buttonStyleOrNull(colors: ThemeColorScheme): SocialLoginButtonStyle? = when (this) {
    LoginType.KAKAO -> SocialLoginButtonStyle(
        backgroundColor = Color(0xFFFEE500),
        textColor = colors.black,
        border = null,
        iconRes = R.drawable.icon_login_kakao,
        iconSize = DpSize(22.scaler, 20.scaler),
    )
    LoginType.GOOGLE -> SocialLoginButtonStyle(
        backgroundColor = colors.white,
        textColor = colors.googleLoginColor,
        border = BorderStroke(1.dp, colors.googleLoginBorderColor),
        iconRes = R.drawable.icon_login_google,
        iconSize = 20.scaler.let { DpSize(it, it) },
    )
    LoginType.EMAIL -> SocialLoginButtonStyle(
        backgroundColor = Color.Transparent,
        textColor = colors.white,
        border = BorderStroke(1.dp, colors.white),
    )
    LoginType.NONE -> null
}

/** 프로필은 로그인 버튼과 다른 로고를 씁니다. 대소문자만 무시하며 미등록 값에는 로고가 없습니다. */
@DrawableRes
fun profileLoginLogoResOrNull(provider: String): Int? = when (provider.lowercase()) {
    "kakao" -> R.drawable.ic_kakao_logo
    "google" -> R.drawable.ic_google_logo
    else -> null
}
