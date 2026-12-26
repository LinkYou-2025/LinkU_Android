package com.linku.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.modifier.ImageShadowStyle
import com.linku.core.designsystem.modifier.outerImageShadowLayer
import com.linku.core.designsystem.modifier.pngShadowLayer

/**
 * [resId]의 원본 비율을 유지하며 바깥쪽에만 그림자를 그립니다. 비트맵으로 디코딩할 수 있는
 * 리소스가 필요합니다. [contentDescription]은 원본에만 적용하며 장식용이면 null을 전달합니다.
 *
 * [shadowOffsetX]와 [shadowOffsetY]의 단위는 dp이고 기본값은 각각 0과 -4입니다.
 * [shadowBlurDp]는 기본 10dp, [shadowColor]는 기본 불투명도 5%의 검정입니다.
 */
@Composable
fun OuterShadowResourceImage(
    resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shadowOffsetX: Int = 0,
    shadowOffsetY: Int = ImageShadowStyle.offsetYDp,
    shadowBlurDp: Int = ImageShadowStyle.blurDp,
    shadowColor: Color = ImageShadowStyle.color,
) {
    val bitmap = ImageBitmap.imageResource(id = resId)
    val aspectRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
    val density = LocalDensity.current

    val shadowPadding = remember(shadowOffsetX, shadowOffsetY, shadowBlurDp) {
        ImageShadowStyle.paddingDp(shadowOffsetX, shadowOffsetY, shadowBlurDp)
    }.dp

    BoxWithConstraints(
        modifier = modifier.aspectRatio(aspectRatio)
    ) {
        val imageWidth = maxWidth
        val imageHeight = maxHeight

        val shadowLayerWidth = imageWidth + shadowPadding * 2
        val shadowLayerHeight = imageHeight + shadowPadding * 3

        val shadowPaddingPx = with(density) { shadowPadding.roundToPx() }

        // 1) 바깥으로 퍼질 수 있게 "더 큰" 그림자 레이어
        Box(
            modifier = Modifier
                .size(shadowLayerWidth, shadowLayerHeight)
                .align(Alignment.Center)
                .outerImageShadowLayer(shadowOffsetX, shadowOffsetY, shadowBlurDp)
        ) {
            // 그림자 실루엣용 이미지
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier
                    .size(imageWidth, imageHeight)
                    .align(Alignment.Center),
                colorFilter = ColorFilter.tint(shadowColor)
            )

            // 실루엣 내부를 지워서 "바깥 그림자"만 남김
            Canvas(
                modifier = Modifier.fillMaxSize()
            ) {
                drawImage(
                    image = bitmap,
                    dstOffset = IntOffset(shadowPaddingPx, shadowPaddingPx),
                    dstSize = IntSize(
                        width = imageWidth.roundToPx(),
                        height = imageHeight.roundToPx()
                    ),
                    blendMode = BlendMode.Clear
                )
            }
        }

        // 2) 실제 원본 이미지
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
        )
    }
}

/*@Composable
fun OuterShadowResourceImage(
    resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shadowOffsetX: Int = 0,
    shadowOffsetY: Int = -4,
    shadowBlurDp: Int = 10,
    shadowColor: Color = Color.Black.copy(alpha = 0.05f),
) {
    val bitmap = ImageBitmap.imageResource(id = resId)
    val aspectRatio = bitmap.width.toFloat() / bitmap.height.toFloat()

    Box(
        modifier = modifier
            // 원래 Image가 하던 "비율에 맞는 높이 계산"을 직접 해줌
            .aspectRatio(aspectRatio)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                // Clear가 정상 동작하려면 오프스크린 합성이 필요함
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        ) {
            // 1. 그림자 실루엣
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .blur(shadowBlurDp.dp)
                    .graphicsLayer {
                        translationX = shadowOffsetX.dp.toPx()
                        translationY = shadowOffsetY.dp.toPx()
                    },
                colorFilter = ColorFilter.tint(shadowColor)
            )

            // 2. 원본 내부 제거
            Canvas(
                modifier = Modifier.matchParentSize()
            ) {
                drawImage(
                    image = bitmap,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(
                        width = size.width.roundToInt(),
                        height = size.height.roundToInt()
                    ),
                    blendMode = BlendMode.Clear
                )
            }
        }

        // 3. 실제 원본 이미지
        Image(
            painter = painterResource(resId),
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxWidth()
                //.matchParentSize()
        )
    }
}*/

/**
 * [painter]를 확대해 겹치는 기존 PNG 시안입니다. 두 이미지가 부모 크기를 따르므로
 * [modifier] 또는 부모 제약으로 크기를 지정합니다. 그림자에도 [contentDescription]에서
 * 파생한 설명을 붙입니다. 비트맵 내부를 지우는 표현에는 [OuterShadowResourceImage]를 사용합니다.
 */
@Composable
fun PngImageWithShadow(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
    ) {
        // 그림자 레이어
        Image(
            painter = painter,
            contentDescription = contentDescription + "의 그림자",
            modifier = Modifier
                .matchParentSize()
                .pngShadowLayer(),
            colorFilter = ColorFilter.tint(ImageShadowStyle.color)
        )

        // 원본 이미지
        Image(
            painter = painter,
            contentDescription = contentDescription,
            modifier = Modifier.matchParentSize()
        )
    }
}
