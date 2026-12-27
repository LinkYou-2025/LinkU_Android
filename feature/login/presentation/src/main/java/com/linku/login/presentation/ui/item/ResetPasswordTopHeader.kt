package com.linku.login.presentation.ui.item


import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.linku.core.designsystem.R
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.LocalColorTheme
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.util.scaler

@Composable
internal fun ResetPasswordTopHeader(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorTheme = MaterialTheme.linkuColors


    // 피그마 기준 해상도(412x917) 대비 반응형 좌표 계산
    val topOffset = (21.scaler)
    val startPadding = (20.scaler)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                top = topOffset,
                start = startPadding
            ),
        contentAlignment = Alignment.TopStart
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_back_black),
            contentDescription = "뒤로가기",
            modifier = Modifier
                .width((11.scaler))  //  너비 반응형 적용
                .height((20.scaler))
                .noRippleClickable { onBack() }
        )
    }
}

@Preview(
    name = "ResetPasswordTopHeader Preview",
    showBackground = true
)
@Composable
private fun ResetPasswordTopHeaderPreview() {

    val colorTheme = LocalColorTheme.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White) //프리뷰라 굳이 수정하지 않음.
    ) {
        ResetPasswordTopHeader(
            onBack = {}
        )
    }
}
