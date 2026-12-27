package com.linku.login.presentation.ui.bottom_sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.preset.OverlayScrim
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.util.scaler


@Composable
fun NoAnimBottomSheet(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {

    val colorTheme = MaterialTheme.linkuColors
    val containerColor = colorTheme.white

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {

        // Scrim(배경 어둡게)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OverlayScrim)
                .noRippleClickable { onDismissRequest() }
        )

        // BottomSheet body (NO animation)
        Surface(
            modifier = Modifier
                .widthIn(max = 600.dp) // 태블릿 가로 모드에서 무한정 늘어남 방지
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            color = containerColor,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // 흰 배경은 화면 아래 끝까지 잇고 내용만 시스템 내비게이션 바 위에 둠
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    .padding(vertical = 12.scaler) // 세로 태딩 반응형 적용함.
            ) {
                content()
            }
        }
    }
}
