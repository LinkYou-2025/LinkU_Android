package com.linku.core.designsystem.preset

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.theme.color.ThemeColorScheme

/** 계정·알림 설정 카드의 공통 외곽입니다. 그림자와 클립의 적용 순서는 각 화면이 결정합니다. */
val SettingsCardShape = RoundedCornerShape(22.dp)

/** 카드 내용의 밀도로 고도를 환산합니다. 레이어 자체에는 별도 클립을 적용하지 않습니다. */
fun Modifier.settingsCardShadow(): Modifier = graphicsLayer {
    shadowElevation = 12.dp.toPx()
    ambientShadowColor = Color.Black.copy(alpha = 0.02f)
    spotShadowColor = Color.Black.copy(alpha = 0.02f)
}

/** 알림 스위치의 트랙과 손잡이 규격입니다. 손잡이 색상은 회색 팔레트의 100 단계와 다릅니다. */
object NotificationSwitchStyle {
    val size = DpSize(46.dp, 26.dp)
    val shape = RoundedCornerShape(12.dp)
    val elevation = 2.dp
    val thumbSize = 21.9.dp
    val thumbColor = Color(0xFFF5F5F5)

    fun track(checked: Boolean, colors: ThemeColorScheme) =
        if (checked) colors.blue[200] else colors.gray[200]
}

/** 마이페이지 비밀번호 변경 화면의 두 입력란은 마스킹할 때 자간 대신 글자 크기를 줄입니다. */
object ChangePasswordStyle {
    val fieldShape = RoundedCornerShape(18.dp)

    fun text(visible: Boolean, colors: ThemeColorScheme) = TextStyle(
        fontSize = if (visible) 14.sp else 10.sp,
        fontWeight = FontWeight.Normal,
        color = colors.black,
    )
}

/** 자주 묻는 질문 하단의 피드백 영역은 높이의 30% 지점부터 흰색으로 채웁니다. */
fun feedbackBackground(colors: ThemeColorScheme) = Brush.verticalGradient(
    colorStops = arrayOf(
        0f to colors.white.copy(alpha = 0.1f),
        0.3f to colors.white,
        1f to colors.white,
    )
)
