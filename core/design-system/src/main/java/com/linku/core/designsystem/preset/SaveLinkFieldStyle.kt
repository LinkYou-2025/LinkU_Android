package com.linku.core.designsystem.preset

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.theme.color.ThemeColorScheme

/** 링크 저장 입력란의 공통 규격입니다. 빈 URL과 제목만 20dp이고 메모는 항상 18dp입니다. */
object SaveLinkFieldStyle {
    val shape = RoundedCornerShape(18.dp)
    val emptyShape = RoundedCornerShape(20.dp)

    /** 비어 있을 때는 단색 선을 사용합니다. 공백도 입력으로 취급할지는 화면이 결정합니다. */
    fun border(empty: Boolean, colors: ThemeColorScheme) =
        if (empty) BorderStroke(1.dp, colors.gray[200]) else BorderStroke(1.dp, colors.maincolor)

    /** 세 입력란이 공유하는 명시적 스타일로, 상위 텍스트 속성을 합치지 않습니다. */
    fun text(colors: ThemeColorScheme, font: FontFamily) = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        color = colors.black,
        fontFamily = font,
    )
}
