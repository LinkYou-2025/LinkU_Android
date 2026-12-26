package com.linku.core.designsystem.preset

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 두 동작을 고정 높이로 표시하는 확인 모달의 규격입니다.
 * 내용에 따라 높이가 늘어나는 공용 모달과 구분하며, 글꼴과 브러시는 각 텍스트가 지정합니다.
 */
object ConfirmationModalStyle {
    val buttonHeight = 50.dp
    val buttonLabel = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium)
    val boldButtonLabel = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold)
}
