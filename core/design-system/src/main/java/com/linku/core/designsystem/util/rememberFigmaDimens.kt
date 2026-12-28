package com.linku.core.designsystem.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val FIGMA_WIDTH = 412f
private const val FIGMA_HEIGHT = 917f

/** 화면 기준 변환 함수입니다. 공급자가 없으면 입력값을 그대로 dp로 사용합니다. */
val LocalFigmaDimens = staticCompositionLocalOf<(Float) -> Dp> {
    { it.dp }
}

/** 현재 [LocalFigmaDimens]로 정수 시안 치수를 dp로 변환합니다. */
val Int.scaler: Dp @Composable get() = LocalFigmaDimens.current(this.toFloat())

/** 현재 [LocalFigmaDimens]로 소수 시안 치수를 반올림 없이 dp로 변환합니다. */
val Float.scaler: Dp @Composable get() = LocalFigmaDimens.current(this)

/**
 * 412×917 시안을 화면에 맞추는 공통 배율입니다. [LocalConfiguration]의 너비나 높이(dp)가
 * 바뀌면 짧은 변을 412, 긴 변을 917과 비교해 두 비율 중 작은 값을 사용합니다.
 * 가로 모드에서도 같은 기준을 쓰며, 부모가 할당한 영역에 맞출 때는 [PixelScaler]를 사용합니다.
 */
@Composable
fun rememberFigmaDimens(): (Float) -> Dp {
    val config = LocalConfiguration.current

    return remember(config.screenWidthDp, config.screenHeightDp) {
        val actualWidth = config.screenWidthDp.toFloat()
        val actualHeight = config.screenHeightDp.toFloat()
        val portraitWidth = minOf(actualWidth, actualHeight)
        val portraitHeight = maxOf(actualWidth, actualHeight)

        val scale = minOf(
            portraitWidth / FIGMA_WIDTH,
            portraitHeight / FIGMA_HEIGHT
        )

        return@remember { px: Float -> (px * scale).dp }
    }
}

/**
 * 화면 너비와 높이(dp)가 바뀔 때 실제 축을 유지해 각각 다시 계산합니다.
 * 첫 함수는 너비/412, 두 번째 함수는 높이/917을 곱합니다. 가로 모드에서도 축을 바꾸지 않습니다.
 */
@Composable
fun rememberFigmaDimensSeparate(): Pair<(Float) -> Dp, (Float) -> Dp> {
    val config = LocalConfiguration.current

    return remember(config.screenWidthDp, config.screenHeightDp) {
        val screenWidth = config.screenWidthDp.toFloat()
        val screenHeight = config.screenHeightDp.toFloat()

        val w: (Float) -> Dp = { px ->
            (px * (screenWidth / FIGMA_WIDTH)).dp
        }

        val h: (Float) -> Dp = { px ->
            (px * (screenHeight / FIGMA_HEIGHT)).dp
        }

        w to h
    }
}
