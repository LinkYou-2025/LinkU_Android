package com.linku.core.designsystem.alarm


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.R
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.LocalFontTheme
import com.linku.core.designsystem.theme.linkuColors


/**
 * 알림 허용을 요청하는 커스텀 다이얼로그입니다.
 *
 * 표시 여부와 권한 요청은 호스트가 관리합니다. 최초 안내에서는 닫을 때 거절 처리를 요청하고
 * 알림 설정 화면에서는 안내만 닫습니다. 허용을 눌러도 [onDismissRequest]를 추가로 호출하지 않습니다.
 *
 * @param onDismissRequest 나중에, 뒤로가기 또는 외부 터치로 닫을 때 실행할 콜백
 * @param onConfirmation 두 번째(허용하기) 버튼을 눌렀을 때 실행되는 콜백
 * @param modifier 안내 내용의 배치에 적용합니다. 기본값은 빈 Modifier입니다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmAllowDialog(
    onDismissRequest: () -> Unit,
    onConfirmation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorTheme = MaterialTheme.linkuColors

    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier
                .width(372.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colorTheme.white)
                .padding(vertical = 28.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_alarm),
                contentDescription = null,
                tint = Color.Unspecified
            )

            Spacer(Modifier.size(12.dp))

            Text(
                text = "링큐의 알림을 받아보세요",
                color = colorTheme.black,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp
            )

            Spacer(Modifier.size(16.dp))

            Text(
                text = "AI 요약 완료, 공유 폴더 업데이트,\n맞춤 큐레이션 등 서비스 이용에 필요한\n알림을 받아보실 수 있습니다.",
                textAlign = TextAlign.Center,
                color = colorTheme.gray[600],
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            Spacer(Modifier.size(19.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.size( 88.dp, 38.dp).
                            clip(RoundedCornerShape(16.dp))
                ) {
                    Text(
                        text = "나중에",
                        fontSize = 14.sp,
                        style = LocalTextStyle.current.copy(
                            brush = colorTheme.maincolor
                        )
                    )
                }

                Spacer(Modifier.width(8.dp))

                TextButton(
                    onClick = onConfirmation,
                    modifier = Modifier.size(88.dp, 38.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colorTheme.maincolor)
                ) {
                    Text(
                        text = "허용하기",
                        fontSize = 14.sp,
                        color = colorTheme.white,
                        fontFamily = LocalFontTheme.current.font,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(Modifier.size(20.dp))
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun AlarmAllowDialogPreview() {
    LinkuPreview {
        AlarmAllowDialog(
            onDismissRequest = {},
            onConfirmation = {}
        )
    }
}
