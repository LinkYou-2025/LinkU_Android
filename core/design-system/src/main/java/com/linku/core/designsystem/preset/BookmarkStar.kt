package com.linku.core.designsystem.preset

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * 북마크 별 벡터의 21×21 viewport 좌표를 실제 아이콘 크기에 맞춰 스케일한 도형이다.
 *
 * drawable과 동일한 윤곽을 사용해 안쪽 그림자가 별 내부에만 그려지도록 한다.
 */
val BookmarkStarShape = GenericShape { size, _ ->
    val scaleX = size.width / 21f
    val scaleY = size.height / 21f

    fun x(value: Float) = value * scaleX
    fun y(value: Float) = value * scaleY

    moveTo(x(9.522f), y(1.705f))
    cubicTo(x(10.042f), y(0.496f), x(11.757f), y(0.496f), x(12.277f), y(1.705f))
    lineTo(x(14.007f), y(5.721f))
    cubicTo(x(14.224f), y(6.225f), x(14.699f), y(6.57f), x(15.246f), y(6.621f))
    lineTo(x(19.599f), y(7.025f))
    cubicTo(x(20.91f), y(7.146f), x(21.44f), y(8.776f), x(20.451f), y(9.645f))
    lineTo(x(17.166f), y(12.531f))
    cubicTo(x(16.753f), y(12.893f), x(16.572f), y(13.452f), x(16.693f), y(13.988f))
    lineTo(x(17.654f), y(18.253f))
    cubicTo(x(17.943f), y(19.537f), x(16.557f), y(20.544f), x(15.425f), y(19.872f))
    lineTo(x(11.665f), y(17.64f))
    cubicTo(x(11.193f), y(17.36f), x(10.606f), y(17.36f), x(10.134f), y(17.64f))
    lineTo(x(6.374f), y(19.872f))
    cubicTo(x(5.243f), y(20.544f), x(3.856f), y(19.537f), x(4.145f), y(18.253f))
    lineTo(x(5.107f), y(13.988f))
    cubicTo(x(5.227f), y(13.452f), x(5.046f), y(12.893f), x(4.633f), y(12.531f))
    lineTo(x(1.348f), y(9.645f))
    cubicTo(x(0.36f), y(8.776f), x(0.889f), y(7.146f), x(2.2f), y(7.025f))
    lineTo(x(6.553f), y(6.621f))
    cubicTo(x(7.1f), y(6.57f), x(7.575f), y(6.225f), x(7.793f), y(5.721f))
    close()
}

/** Figma의 북마크 별에 지정된 안쪽 그림자 값이다. */
val BookmarkStarInnerShadow = Shadow(
    radius = 2.dp,
    spread = 0.dp,
    color = Color.Black.copy(alpha = 0.12f),
    offset = DpOffset(x = 0.dp, y = 2.dp),
)
