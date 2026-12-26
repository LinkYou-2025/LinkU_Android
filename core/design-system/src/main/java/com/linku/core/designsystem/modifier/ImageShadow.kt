package com.linku.core.designsystem.modifier

import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max

/** 이미지 실루엣의 기본 그림자입니다. 본문용 검정과 색이 다른 순수 검정을 사용합니다. */
object ImageShadowStyle {
    const val offsetYDp = -4
    const val blurDp = 10
    val color = Color.Black.copy(alpha = 0.05f)

    /** 비트맵의 바깥 그림자가 번질 공간을 두 축의 이동 거리와 블러 반경으로 계산합니다. */
    fun paddingDp(offsetXDp: Int, offsetYDp: Int, blurDp: Int): Int = max(
        blurDp * 3,
        max(abs(offsetXDp), abs(offsetYDp)) + blurDp * 3
    )
}

/**
 * 내부를 지울 그림자 레이어만 별도 버퍼에 합성합니다. 원본 이미지에는 적용하지 않습니다.
 * 오프셋을 레이어의 밀도로 변환한 뒤 블러를 적용하는 순서를 유지합니다.
 */
fun Modifier.outerImageShadowLayer(offsetXDp: Int, offsetYDp: Int, blurDp: Int): Modifier =
    graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
        translationX = offsetXDp.dp.toPx()
        translationY = offsetYDp.dp.toPx()
    }.blur(blurDp.dp)

/** 기존 PNG 시안 전용 효과입니다. 실루엣을 5% 확대하며 내부를 지우지 않습니다. */
fun Modifier.pngShadowLayer(): Modifier =
    graphicsLayer {
        scaleX = 1.05f
        scaleY = 1.05f
    }.offset(y = ImageShadowStyle.offsetYDp.dp)
        .blur(ImageShadowStyle.blurDp.dp)
