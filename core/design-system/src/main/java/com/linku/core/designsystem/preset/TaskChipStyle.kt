package com.linku.core.designsystem.preset

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.theme.color.ThemeColorScheme

/** 홈 상황 선택 칩의 외곽과 이름입니다. 선택 시 글자색은 호출부의 그라데이션이 결정합니다. */
object TaskChipStyle {
    val shape = RoundedCornerShape(10.dp)
    val horizontalPadding = 15.dp
    val verticalPadding = 8.dp

    fun label(selected: Boolean, colors: ThemeColorScheme, font: FontFamily) = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        color = if (selected) Color.Unspecified else colors.gray[800],
        fontFamily = font,
    )
}
