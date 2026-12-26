package com.linku.core.designsystem.preset

import androidx.annotation.DrawableRes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.R
import com.linku.core.designsystem.modifier.gradientTint
import com.linku.core.designsystem.theme.color.ThemeColorScheme

/** 하단 바 아이콘의 원본 비율과 배율입니다. [size]의 수치는 표시 dp가 아닙니다. */
class NavigationIcon internal constructor(
    @DrawableRes val icon: Int,
    val size: Size,
    val magnification: Float,
)

/** 탭의 순서·선택·이동과 무관한 하단 바 규격입니다. */
object NavigationBarStyle {
    val home = NavigationIcon(R.drawable.ic_home_login_shell_navigation, Size(26f, 26f), 1.2f)
    val file = NavigationIcon(R.drawable.ic_file, Size(27.85f, 26f), 1.2f)
    val curation = NavigationIcon(R.drawable.ic_curation, Size(31f, 13.78f), 0.75f)
    val myPage = NavigationIcon(R.drawable.ic_mypage, Size(27.83f, 27.83f), 1.2f)

    private val iconHeight = 24.dp

    /** 기준 높이에 원본의 가로세로 비율을 반영한 뒤 두 축에 같은 배율을 적용합니다. */
    fun displaySize(size: Size, magnification: Float) = DpSize(
        width = iconHeight * size.width / size.height * magnification,
        height = iconHeight * magnification,
    )

    /** 가로로 긴 큐레이션 로고는 상단 여백과 그리기 위치를 별도로 보정합니다. */
    fun topPadding(isCuration: Boolean) = if (isCuration) 20.dp else 14.dp
    fun iconOffsetY(isCuration: Boolean) = if (isCuration) (-2).dp else 0.dp

    /** 선택한 이름에는 아이콘과 같은 브러시를, 나머지에는 하단 바 전용 회색을 적용합니다. */
    fun label(selected: Boolean, colors: ThemeColorScheme, font: FontFamily): TextStyle {
        return if (selected) {
            labelStyle.copy(brush = colors.maincolor, fontFamily = font)
        } else {
            labelStyle.copy(color = Color(0xFFCACACA), fontFamily = font)
        }
    }

    private val labelStyle = TextStyle(
        fontSize = 12.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.W400,
    )

    val addButtonSize = DpSize(57.6.dp, 48.dp)
    val addButtonShape = RoundedCornerShape(14.dp)
    val addIconSize = 20.dp
    const val addIconFraction = 20f / 57f
}

/** 탭은 선택된 동안, 가운데 버튼은 눌린 동안만 원본 아이콘 위에 메인 그라데이션을 합성합니다. */
fun Modifier.navigationIconGradient(active: Boolean, colors: ThemeColorScheme): Modifier =
    if (active) gradientTint(brush = colors.maincolor) else this
