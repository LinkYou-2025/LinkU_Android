package com.linku.core.designsystem.util

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * 부모가 허용한 [maxWidth]·[maxHeight]와 시안의 [baseWidth]·[baseHeight]를 축별로 비교합니다.
 * 각 변의 방향을 유지하고 생성 시 배율을 결정하므로 부모 제약이나 시안 크기가 바뀌면
 * 해당 위치에서 새로 생성합니다. 화면 기준 배율인 [rememberFigmaDimens]와 구분합니다.
 */
class PixelScaler(
    val maxWidth: Dp,
    val maxHeight: Dp,
    val baseWidth: Dp,
    val baseHeight: Dp
) {
    private val scaleW = maxWidth / baseWidth
    private val scaleH = maxHeight / baseHeight

    /** 두 축 모두 부모 영역에 들어가도록 작은 비율을 선택합니다. */
    val scale = minOf(scaleW, scaleH)

    /** 시안의 dp 값에 [scale]을 적용합니다. */
    fun Dp.scaled() = this * scale

    /** 입력의 숫자에 [scale]을 곱해 항상 sp로 반환합니다. */
    fun TextUnit.scaled() = (this.value * scale).sp
}
