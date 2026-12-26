package com.linku.file.presentation.ui.item

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 모서리와 블러 경계에서 떨어진 내부 픽셀로 실제 마스크 합성 순서를 검사합니다. */
@RunWith(AndroidJUnit4::class)
class FolderMaskTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun frontBrushCoversTranslatedBackdropAndOpaqueBaseOnlyInsideTheMask() {
        val front = mutableStateOf(Color.Transparent)
        compose.setContent {
            val layer = rememberGraphicsLayer()
            Box(
                Modifier
                    .testTag("mask")
                    .size(174.dp, 116.dp)
                    .background(Color.White)
                    .drawWithContent {
                        layer.record {
                            // 왼쪽 아래 1/4만 칠합니다. 마스크 안에서 위로 29dp 이동해야 합니다.
                            drawRect(
                                color = Color.Green,
                                topLeft = Offset(0f, size.height / 2f),
                                size = Size(size.width / 2f, size.height / 2f),
                            )
                        }
                        drawContent()
                    }
            ) {
                FolderMask(
                    modifier = Modifier.fillMaxSize(),
                    brush = SolidColor(front.value),
                    baseColor = Color.Red.copy(alpha = 0.2f),
                    backdropLayer = layer,
                    backdropOffsetY = 29.dp,
                )
            }
        }

        fun checkPixels(left: Color, right: Color) {
            val pixels = compose.onNodeWithTag("mask").captureToImage().toPixelMap()
            val y = pixels.height * 3 / 8
            assertEquals(left, pixels[pixels.width / 4, y])
            assertEquals(right, pixels[pixels.width * 3 / 4, y])
            assertEquals(Color.White, pixels[pixels.width * 3 / 4, pixels.height / 20])
        }

        checkPixels(Color.Green, Color.Red)
        compose.runOnIdle { front.value = Color.Blue }
        checkPixels(Color.Blue, Color.Blue)
    }
}
