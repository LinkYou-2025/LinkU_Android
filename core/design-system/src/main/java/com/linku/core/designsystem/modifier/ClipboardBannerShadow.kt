package com.linku.core.designsystem.modifier

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp

/**
 * 붙여넣기 배너의 바깥쪽까지 번지는 보라색 그림자입니다. 배너의 50% 모서리와 달리
 * 그림자 반경은 50dp이며 각 치수는 그리는 시점의 밀도와 영역으로 환산합니다.
 */
fun Modifier.clipboardBannerShadow(): Modifier = drawBehind {
    val shadowColor = Color(0xFF8447DF).copy(alpha = 0.35f).toArgb()
    val blurPx = 10.dp.toPx()
    val spreadPx = 4.dp.toPx()
    val radiusPx = 50.dp.toPx()

    drawIntoCanvas { canvas ->
        val shadowPaint = Paint().asFrameworkPaint().apply {
            isAntiAlias = true
            color = android.graphics.Color.TRANSPARENT
            setShadowLayer(blurPx, 0f, 4.dp.toPx(), shadowColor)
        }
        canvas.nativeCanvas.drawRoundRect(
            -spreadPx,
            -spreadPx,
            size.width + spreadPx,
            size.height + spreadPx,
            radiusPx,
            radiusPx,
            shadowPaint,
        )
    }
}
