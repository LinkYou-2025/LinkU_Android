package com.linku.core.designsystem.preset

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.modifier.ShadowStyle
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.util.scaler

/** 키워드 칩의 시각적 강조 단계입니다. 순위와 화면 슬롯의 대응은 호출부가 결정합니다. */
enum class KeywordChipLevel { HIGH, MIDDLE, LOW }

/**
 * 키워드 칩의 내부 치수와 글자, 배경 바깥에 적용할 효과입니다.
 * [shadow]가 있으면 고도 그림자를, 없으면 배경과 글자를 포함한 칩 전체에 [alpha]를 적용합니다.
 * [minHeight]는 여러 줄의 글자가 늘어날 수 있도록 최소 높이로 사용합니다.
 */
class KeywordChipStyle internal constructor(
    val horizontalPadding: Dp,
    val minHeight: Dp,
    val cornerRadius: Dp,
    val textStyle: TextStyle,
    val shadow: ShadowStyle? = null,
    val alpha: Float = 1f,
)

/**
 * 현재 화면 배율로 치수를 계산하고 [LocalTextStyle]의 글꼴·자간 등 지정하지 않은 속성을 상속합니다.
 * 상위 스타일, 색상 또는 창 크기가 달라지면 새 공급값을 읽도록 구성 중에 호출합니다.
 */
@Composable
fun KeywordChipLevel.toKeywordChipStyle(): KeywordChipStyle {
    val colors = MaterialTheme.linkuColors
    val low = this == KeywordChipLevel.LOW
    val high = this == KeywordChipLevel.HIGH
    val radius = if (low) 18.scaler else 20.scaler
    return KeywordChipStyle(
        horizontalPadding = when (this) {
            KeywordChipLevel.HIGH -> 24.scaler
            KeywordChipLevel.MIDDLE -> 22.scaler
            KeywordChipLevel.LOW -> 20.scaler
        },
        minHeight = if (low) 42.scaler else 54.scaler,
        cornerRadius = radius,
        textStyle = LocalTextStyle.current.copy(
            fontSize = if (low) 16.sp else 20.sp,
            lineHeight = 25.sp,
            fontWeight = if (high) FontWeight.SemiBold else FontWeight.Medium,
            color = if (low) colors.curationKeywordChipTextColorLow else colors.curationKeywordChipTextColor,
            textAlign = TextAlign.Center,
        ),
        shadow = if (high) {
            ShadowStyle(
                elevation = 20.scaler,
                shape = RoundedCornerShape(radius),
                spotColor = colors.curationKeywordChipShadowColor,
                ambientColor = colors.curationKeywordChipShadowColor,
            )
        } else null,
        alpha = when (this) {
            KeywordChipLevel.HIGH -> 1f
            KeywordChipLevel.MIDDLE -> 0.9f
            KeywordChipLevel.LOW -> 0.65f
        },
    )
}
