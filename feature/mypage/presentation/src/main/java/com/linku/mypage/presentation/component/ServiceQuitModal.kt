package com.linku.mypage.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.R
import com.linku.core.designsystem.component.ModalWindowStyle
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.LocalFontTheme
import com.linku.core.designsystem.preset.ConfirmationModalStyle
import com.linku.core.designsystem.theme.linkuColors

@Composable
fun ServiceQuitModal(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = MaterialTheme.linkuColors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ModalWindowStyle.shape)
            .background(colors.white),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column (
            modifier = Modifier
                .wrapContentSize()
                .padding(top = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.ic_linku_blur),
                contentDescription = null,
                modifier = Modifier
                    .height(30.dp)
            )
        }

        Text(
            text = "정말 계정을 탈퇴하시겠습니까?",
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = LocalFontTheme.current.font,
            color = colors.black,
            modifier = Modifier.padding(top = 15.dp)
        )

        Text(
            text = "계정을 탈퇴하면 14일 이후\n회원님의 모든 활동 정보가 삭제됩니다.",
            fontSize = 15.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Normal,
            fontFamily = LocalFontTheme.current.font,
            color = colors.gray[600],
            modifier = Modifier.padding(top = 13.dp)
        )

        Row(
            modifier = Modifier
                .padding(top = 20.dp, start = 27.dp, end = 27.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(ConfirmationModalStyle.buttonHeight)
                    .clip(ModalWindowStyle.buttonShape)
                    .border(BorderStroke(1.dp, brush = colors.maincolor), ModalWindowStyle.buttonShape)
                    .background(colors.white)
                    .noRippleClickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "취소하기",
                    style = ConfirmationModalStyle.buttonLabel.copy(
                        brush = colors.maincolor,
                        fontFamily = LocalFontTheme.current.font
                    ),
                    modifier = Modifier
                        .graphicsLayer(alpha = 0.99f) // brush 적용 시 필수
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(ConfirmationModalStyle.buttonHeight)
                    .clip(ModalWindowStyle.buttonShape)
                    .background(brush = colors.maincolor)
                    .noRippleClickable { onConfirm() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "탈퇴하기",
                    style = ConfirmationModalStyle.buttonLabel.copy(fontFamily = LocalFontTheme.current.font),
                    color = colors.white
                )
            }
        }

        Spacer(modifier = Modifier.height(23.dp))
    }
}

@Preview(showBackground = false)
@Composable
fun PreviewServiceQuitModal() {
    ServiceQuitModal(
        onDismiss = {},
        onConfirm = {}
    )
}