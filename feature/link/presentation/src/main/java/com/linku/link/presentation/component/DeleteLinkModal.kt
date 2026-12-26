package com.linku.link.presentation.component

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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.R
import com.linku.core.designsystem.component.BrushText
import com.linku.core.designsystem.component.ModalWindowStyle
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.preset.ConfirmationModalStyle
import com.linku.core.designsystem.theme.linkuColors

@Composable
fun DeleteLinkModal(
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
                    .height(25.dp)
            )
        }

        Text(
            text = "해당 링크를 삭제하시겠습니까?",
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = colors.black,
            modifier = Modifier.padding(top = 15.dp)
        )

        Text(
            text = "삭제 시 해당 링크가 영구적으로 제거되며\n복구가 불가능합니다.",
            fontSize = 15.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Normal,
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
                BrushText(
                    text = "취소하기",
                    brush = colors.maincolor,
                    style = ConfirmationModalStyle.buttonLabel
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
                    text = "삭제하기",
                    fontSize = ConfirmationModalStyle.buttonLabel.fontSize,
                    fontWeight = ConfirmationModalStyle.buttonLabel.fontWeight,
                    color = colors.white
                )
            }
        }

        Spacer(modifier = Modifier.height(23.dp))
    }
}

@Preview(showBackground = false)
@Composable
fun PreviewDeleteLinkModal() {
    ThemeProvider {
        DeleteLinkModal(
            onDismiss = {},
            onConfirm = {}
        )
    }
}