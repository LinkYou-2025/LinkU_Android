package com.linku.core.designsystem.preset

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.R
import com.linku.core.designsystem.theme.color.ThemeColorScheme

/** 파일 플로팅 버튼과 펼친 메뉴의 규격입니다. 버튼 좌표와 사용 가능한 높이는 호스트가 측정합니다. */
object FileFabStyle {
    val buttonSize = 60.dp
    val menuWidth = 208.dp
    val menuShape = RoundedCornerShape(22.dp)
    val itemHeight = 21.dp
    val itemSpacing = 15.dp
    val horizontalPadding = 24.dp
    val verticalPadding = 20.dp
    val iconSlotSize = DpSize(width = 19.dp, height = 21.dp)
    val iconLabelGap = 13.dp
    val labelSize = 15.sp
    val labelWeight = FontWeight.Normal
    val labelLineHeight = 22.sp

    /** 비활성 항목도 동일한 아이콘과 이름을 사용하고 색상만 연하게 표시합니다. */
    fun contentColor(enabled: Boolean, colors: ThemeColorScheme) =
        if (enabled) colors.gray[800] else colors.gray[500]

    /** 열림 상태에 맞는 버튼 그림을 선택합니다. */
    @DrawableRes
    fun buttonIcon(expanded: Boolean) = if (expanded) {
        R.drawable.ic_file_floating_menu_close
    } else {
        R.drawable.ic_file_floating_menu_add
    }

    /** 메뉴가 구성되는 환경의 리소스 색상으로 그림자를 만듭니다. */
    @Composable
    fun menuShadow() = Shadow(
        radius = 7.5.dp,
        spread = 0.dp,
        color = colorResource(R.color.file_floating_menu_shadow),
        alpha = 0.1f,
        offset = DpOffset(x = 0.dp, y = 4.dp),
    )

    /** 버튼이 속한 창에서 그림자 색상을 다시 읽습니다. */
    @Composable
    fun buttonShadow() = Shadow(
        radius = 10.dp,
        spread = 0.dp,
        color = colorResource(R.color.file_floating_button_shadow),
        alpha = 0.3f,
        offset = DpOffset(x = 0.dp, y = 4.dp),
    )
}

/** 그림자 위에 펼침 상태에 맞는 원형 배경을 그립니다. */
fun Modifier.fileFabBackground(expanded: Boolean, colors: ThemeColorScheme): Modifier =
    if (expanded) background(colors.white, CircleShape) else background(colors.maincolor, CircleShape)
