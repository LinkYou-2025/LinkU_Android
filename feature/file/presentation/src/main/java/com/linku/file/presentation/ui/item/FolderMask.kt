package com.linku.file.presentation.ui.item

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.preset.FolderCardStyle
import com.linku.core.designsystem.preset.FolderMaskShape
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.linkuColors

@Composable
internal fun FolderMask(
    modifier: Modifier
) {
    val colors = MaterialTheme.linkuColors

    FolderMask(
        modifier = modifier,
        brush = FolderCardStyle.skeletonBrush(colors),
        baseColor = colors.gray[200],
        shadow = null,
    )
}

@Composable
internal fun FolderMask(
    modifier: Modifier,
    brush: Brush,
    baseColor: Color,
    shadow: Shadow? = null,
    backdropLayer: GraphicsLayer? = null,
    backdropOffsetY: Dp = 0.dp,
    backdropBlurRadius: Dp = 0.dp,
) {
    Box(
        modifier = modifier,
    ) {
        if (shadow != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .dropShadow(
                        shape = FolderMaskShape,
                        shadow = shadow,
                    )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(FolderMaskShape)
                .drawWithCache {
                    val backdropOffsetYPx = backdropOffsetY.toPx()
                    val blurRadiusPx = backdropBlurRadius.toPx()
                    val blurEffect = if (backdropLayer != null) {
                        FolderCardStyle.backdropBlur(blurRadiusPx)
                    } else {
                        null
                    }

                    // 그림자는 클립 밖에 둡니다. 안쪽은 불투명 바탕, 뒤쪽 종이, 전면 브러시 순으로 합성합니다.
                    onDrawBehind {
                        drawRect(color = baseColor.copy(alpha = 1f))

                        backdropLayer?.let { layer ->
                            layer.renderEffect = blurEffect
                            translate(top = -backdropOffsetYPx) {
                                drawLayer(layer)
                            }
                        }

                        drawRect(brush = brush)
                    }
                }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FolderMaskPreview() {
    LinkuPreview {
        FolderMask(
            Modifier
                .fillMaxWidth()
                .height(116.dp)
        )
    }
}
