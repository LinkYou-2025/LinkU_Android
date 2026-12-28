package com.linku.core.designsystem.modifier

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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

/** 스켈레톤 합성 범위와 로딩 종료 후 콘텐츠 복원을 비교합니다. */
@RunWith(AndroidJUnit4::class)
class SkeletonTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun shimmerCoversOnlyDrawnContentAndPreservesTheOuterBackground() {
        val loading = mutableStateOf(true)
        compose.setContent {
            Box(
                Modifier
                    .testTag("skeleton")
                    .size(48.dp)
                    .background(Color.White)
                    // 어느 프레임에서 읽어도 합성 범위만 비교할 수 있도록 두 색을 같게 둡니다.
                    .skeleton(loading.value, baseColor = Color.Blue, highlightColor = Color.Blue)
                    .drawBehind {
                        drawRect(Color.Red, size = Size(size.width / 2f, size.height))
                    }
            )
        }

        fun assertPixels(content: Color) {
            val pixels = compose.onNodeWithTag("skeleton").captureToImage().toPixelMap()
            val y = pixels.height / 2
            assertEquals(content, pixels[pixels.width / 4, y])
            assertEquals(Color.White, pixels[pixels.width * 3 / 4, y])
        }

        assertPixels(Color.Blue)
        compose.runOnIdle { loading.value = false }
        assertPixels(Color.Red)
    }
}
