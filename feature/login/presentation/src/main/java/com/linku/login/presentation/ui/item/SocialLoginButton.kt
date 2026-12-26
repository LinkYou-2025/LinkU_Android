package com.linku.login.presentation.ui.item

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.designsystem.mapping.SocialLoginButtonStyle
import com.linku.core.designsystem.mapping.buttonStyleOrNull
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.util.scaler

@Composable
internal fun SocialLoginButton(
    modifier: Modifier = Modifier,
    type: LoginType,
    onClick: () -> Unit = {}
) {
    val text = when (type) {
        LoginType.KAKAO -> "카카오로 시작하기"
        LoginType.GOOGLE -> "Google로 시작하기"
        LoginType.EMAIL -> "이메일로 시작하기"
        LoginType.NONE -> return
    }
    val style = type.buttonStyleOrNull(MaterialTheme.linkuColors) ?: return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = SocialLoginButtonStyle.maxWidth),
        color = style.backgroundColor,
        shape = SocialLoginButtonStyle.shape,
        border = style.border
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onClick
                )
                // 높이를 고정하지 않고 텍스트 위아래 패딩으로 보장 (글씨 크기 반응형)
                .padding(SocialLoginButtonStyle.padding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {

            style.iconRes?.let { iconRes ->
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(style.iconSize)
                )

                Spacer(modifier = Modifier.width(SocialLoginButtonStyle.iconSpacing))
            }

            Text(
                text = text,
                color = style.textColor,
                style = SocialLoginButtonStyle.labelStyle
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SocialLoginButtonPreview() {

    val colorTheme = MaterialTheme.linkuColors

    LinkuPreview {
        Box(
            modifier = Modifier
                .fillMaxSize()
                //  프리뷰용 배경 (피그마 그라데이션)
                .background(brush = colorTheme.maincolor),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = (20.scaler)), // 좌우 여백 20
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy((10.scaler)) //반응형으로 변경.ㄴ
            ) {

                // 카카오
                SocialLoginButton(
                    type = LoginType.KAKAO
                )

                // 구글
                SocialLoginButton(
                    type = LoginType.GOOGLE
                )

                // 이메일
                SocialLoginButton(
                    type = LoginType.EMAIL
                )
            }
        }
    }
}
