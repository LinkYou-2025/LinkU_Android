package com.linku.core.designsystem.preset

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.modifier.ShadowStyle
import com.linku.core.designsystem.theme.color.ThemeColorScheme

/**
 * 카드의 종이와 하단 마스크에 쓰는 규격입니다. 실제 카드와 스켈레톤의 기준 크기는 서로 다릅니다.
 * 모서리와 마스크의 그림자·블러는 고정 dp이고, 종이 모서리와 마스크 높이는 카드 배율을 따릅니다.
 */
object FolderCardStyle {
    val size = DpSize(165.3.dp, 145.8535.dp)
    val shape = RoundedCornerShape(28.5.dp)
    val skeletonSize = DpSize(174.dp, 154.041.dp)
    val skeletonShape = RoundedCornerShape(25.dp)
    val maskHeight = 116.dp
    val blurRadius = 4.dp

    /** 부모가 실제로 허용한 두 축 중 작은 비율로 카드 내부를 확대·축소합니다. */
    fun scale(width: Dp, height: Dp, base: DpSize) = minOf(width / base.width, height / base.height)

    /** 종이의 모서리만 카드에 맞춰 확대하고 고도는 그대로 둡니다. */
    fun paperShadow(scale: Float) = ShadowStyle(
        elevation = 4.dp,
        ambientColor = Color.Black.copy(alpha = 0.5f),
        spotColor = Color.Black.copy(alpha = 0.5f),
        shape = RoundedCornerShape(18.dp * scale),
    )

    val maskShadow = Shadow(
        radius = 10.dp,
        spread = 0.dp,
        offset = DpOffset(x = 0.dp, y = (-4).dp),
        color = Color.Black,
        alpha = 0.1f,
    )

    /** 스켈레톤 전면의 기존 정지점 순서와 투명도를 유지합니다. */
    fun skeletonBrush(colors: ThemeColorScheme) = Brush.verticalGradient(
        colorStops = arrayOf(
            1.0f to colors.gray[100].copy(alpha = 0.7f),
            0.2f to colors.gray[200].copy(alpha = 1.0f),
        )
    )

    /** 그리기 캐시에서 현재 밀도로 환산한 반경을 받습니다. 0 이하면 이전 효과를 해제합니다. */
    fun backdropBlur(radiusPx: Float) = if (radiusPx > 0f) {
        BlurEffect(radiusX = radiusPx, radiusY = radiusPx)
    } else null
}

/** 174×116 원본 윤곽을 그리는 순간의 가로·세로 크기에 각각 맞춥니다. */
val FolderMaskShape = GenericShape { size, _ ->
    val sx = size.width / 174f
    val sy = size.height / 116f

    fun x(value: Float) = value * sx
    fun y(value: Float) = value * sy

    moveTo(x(0f), y(25.77f))
    cubicTo(x(0f), y(11.96f), x(11.19f), y(0.77f), x(25f), y(0.77f))
    lineTo(x(46.8f), y(0.77f))
    cubicTo(x(51.82f), y(0.77f), x(56.56f), y(3.05f), x(59.68f), y(6.98f))
    cubicTo(x(62.81f), y(10.91f), x(67.55f), y(13.2f), x(72.57f), y(13.2f))
    lineTo(x(149f), y(13.2f))
    cubicTo(x(162.81f), y(13.2f), x(174f), y(24.39f), x(174f), y(38.2f))
    lineTo(x(174f), y(91f))
    cubicTo(x(174f), y(104.81f), x(162.81f), y(116f), x(149f), y(116f))
    lineTo(x(25f), y(116f))
    cubicTo(x(11.19f), y(116f), x(0f), y(104.81f), x(0f), y(91f))

    close()
}
