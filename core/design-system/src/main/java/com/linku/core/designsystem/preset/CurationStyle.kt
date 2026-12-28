package com.linku.core.designsystem.preset

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.component.LinkCardStyle
import com.linku.core.designsystem.modifier.dropShadow
import com.linku.core.designsystem.theme.color.ThemeColorScheme
import com.linku.core.designsystem.util.scaler

/** 큐레이션 섹션 제목과 추천 링크 페이지 표시 규격입니다. */
object CurationStyle {
    /** 상위 글꼴·자간을 상속하며, 하단 문구의 16sp와 구분되는 섹션 제목입니다. */
    @Composable
    fun sectionTitle(colors: ThemeColorScheme) = LocalTextStyle.current.copy(
        brush = colors.emotionTitleGradient,
        fontSize = 18.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.SemiBold,
    )

    val dotHeight = 6.dp
    fun dotWidth(selected: Boolean) = if (selected) 32.dp else 6.dp
    fun dotShape(selected: Boolean) = RoundedCornerShape(if (selected) 3.5.dp else 6.dp)
    fun dotColor(selected: Boolean, colors: ThemeColorScheme) =
        if (selected) colors.blue[200] else colors.gray[400]
}

/** 추천 카드의 외곽과 동일한 도형에 기존 Figma 그림자 필터를 적용합니다. */
fun Modifier.recommendedLinkShadow(): Modifier = dropShadow(
    shape = LinkCardStyle.shape,
    color = Color(0x08000000),
    blur = 15.dp,
    offsetY = 4.dp,
)

/** 큐레이션 배경의 원형 하이라이트입니다. 화면 배율과 픽셀 밀도는 별개로 적용합니다. */
object CurationHighlight {
    const val alpha = 0.12f
    val size: Dp
        @Composable get() = 321.scaler

    /** 구성 시 전달된 지름을 현재 밀도로 환산합니다. 부모의 그리기 영역에 따라 자르지 않습니다. */
    @Composable
    fun brush(color: Color, alpha: Float, size: Dp): Brush {
        val radiusPx = with(LocalDensity.current) { (size / 2).toPx() }
        return Brush.radialGradient(
            colorStops = arrayOf(
                0f to color.copy(alpha = alpha),
                1f to Color.Transparent
            ),
            center = Offset(radiusPx, radiusPx),
            radius = radiusPx
        )
    }
}
