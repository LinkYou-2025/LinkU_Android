package com.linku.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.linkuColors
import kotlinx.coroutines.delay

/**
 * [toastMessage]를 현재 테마의 검은 배경과 흰 글자로 표시합니다.
 * [modifier]로 위치를 지정하며 노출 시간은 호출부가 관리합니다.
 * 3초 뒤 종료 요청이 필요하면 [TimedCustomToastMessage]를 사용합니다.
 */
@Composable
fun CustomToastMessage(
    toastMessage: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.linkuColors

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color = colors.black)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = toastMessage,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            color = colors.white
        )
    }
}

/**
 * [visible]이 참이면 [toastMessage]를 표시하고 3초 뒤 [onDismiss]를 한 번 호출합니다.
 * 호출 화면이 [visible]을 거짓으로 바꿔야 종료 애니메이션이 시작됩니다.
 *
 * 표시 중 문구가 바뀌면 새로 3초를 기다립니다. 같은 문구의 단순 재구성으로는 다시 시작하지
 * 않으며, 숨기거나 화면을 벗어나면 진행 중인 대기를 취소합니다.
 */
@Composable
fun TimedCustomToastMessage(
    visible: Boolean,
    toastMessage: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(visible, toastMessage) {
        if (visible) {
            delay(3000)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier
    ) {
        CustomToastMessage(
            toastMessage = toastMessage
        )
    }
}

@Preview(showBackground = false)
@Composable
private fun PreviewCustomToastMessage() {
    ThemeProvider {
        CustomToastMessage(
            toastMessage = "링크가 저장되었습니다!"
        )
    }
}
