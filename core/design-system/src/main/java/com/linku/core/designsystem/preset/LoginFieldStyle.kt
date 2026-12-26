package com.linku.core.designsystem.preset

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.theme.color.ThemeColorScheme
import com.linku.core.designsystem.util.scaler

/** 로그인 입력란의 공통 테두리와 서로 다른 안쪽 배경입니다. */
object LoginFieldStyle {
    val maxWidth: Dp
        @Composable get() = 372.scaler
    val strokeWidth = 1.dp
    val textShape = RoundedCornerShape(18.dp)
    val passwordShape = RoundedCornerShape(16.dp)

    /** 일반 입력은 자간을 상속하고 비밀번호 입력은 표시 상태에 맞는 자간을 전달합니다. */
    fun text(base: TextStyle, colors: ThemeColorScheme, letterSpacing: TextUnit = base.letterSpacing) =
        base.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            color = colors.black,
            letterSpacing = letterSpacing,
        )
}

/**
 * 구성 단계에서 계산한 [strokeWidthPx]로 선을 안쪽에 맞추고 실제 그리기 영역에 테두리를 그립니다.
 * 배경 모서리와 무관하게 테두리 반경은 두 입력란 모두 16dp입니다.
 */
fun Modifier.loginFieldBorder(brush: Brush, strokeWidthPx: Float): Modifier = drawBehind {
    val inset = strokeWidthPx / 2
    drawRoundRect(
        brush = brush,
        topLeft = Offset(inset, inset),
        size = Size(size.width - strokeWidthPx, size.height - strokeWidthPx),
        cornerRadius = CornerRadius(16.dp.toPx()),
        style = Stroke(width = LoginFieldStyle.strokeWidth.toPx()),
    )
}

/** 가입 옵션의 선택 배경은 파랑과 보라의 불투명도가 서로 다릅니다. */
object SignUpOptionStyle {
    val shape = RoundedCornerShape(18.dp)

    fun selectedBackground(colors: ThemeColorScheme) = Brush.horizontalGradient(
        listOf(colors.blue[200].copy(alpha = 0.18f), colors.purple[200].copy(alpha = 0.16f))
    )

    fun border(selected: Boolean, colors: ThemeColorScheme): Brush =
        if (selected) colors.maincolor else SolidColor(colors.gray[400])

    fun textColor(selected: Boolean, colors: ThemeColorScheme) =
        if (selected) colors.black else colors.gray[500]
}
