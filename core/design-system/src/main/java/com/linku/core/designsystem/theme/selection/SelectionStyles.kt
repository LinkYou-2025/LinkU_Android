package com.linku.core.designsystem.theme.selection

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.R
import com.linku.core.designsystem.theme.color.ThemeColorScheme

/** 홈 감정 선택기의 외곽입니다. 클릭 영역은 내부 여백을 적용한 뒤 화면에서 연결합니다. */
fun Modifier.emotionIconFrame(colors: ThemeColorScheme, selected: Boolean): Modifier {
    val shape = RoundedCornerShape(18.dp)
    val frame = size(50.dp).clip(shape)
    val background = if (selected) {
        frame.background(brush = colors.backgroundmaincolor, shape = shape)
            .border(width = 1.dp, brush = colors.maincolor, shape = shape)
    } else {
        frame.background(color = colors.gray[100], shape = shape)
    }
    return background.padding(8.dp)
}

/** 마이페이지 관심사와 저장 목적 선택 행의 외곽 및 체크 표시입니다. */
object CustomInfoSelectionStyle {
    val shape = RoundedCornerShape(18.dp)
    val iconSize = 22.dp

    fun borderColor(colors: ThemeColorScheme, selected: Boolean): Color =
        if (selected) colors.blue[100] else colors.gray[200]

    /** 선택 배경은 일반 파랑 50 단계와 색상이 다릅니다. */
    fun backgroundColor(colors: ThemeColorScheme, selected: Boolean): Color =
        if (selected) Color(0xFFF5F8FF) else colors.white

    @DrawableRes
    fun checkIcon(selected: Boolean): Int =
        if (selected) R.drawable.ic_checkbox_checked else R.drawable.ic_checkbox_empty_white
}
