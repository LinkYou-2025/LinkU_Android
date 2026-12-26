package com.linku.core.designsystem.mapping

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import com.linku.core.designsystem.theme.color.ThemeColorScheme

/** 화면이 응답 순서대로 지정하는 감정 분석 막대의 순위입니다. */
enum class CurationEmotionRank(private val blueLevel: Int) {
    FIRST(300),
    SECOND(200),
    THIRD(100);

    /** 자리표시자처럼 색이 지정되면 투명색까지 그대로 사용하고, 미지정일 때만 순위 색을 읽습니다. */
    fun barColor(colors: ThemeColorScheme, color: Color = Color.Unspecified): Color =
        color.takeOrElse { colors.blue[blueLevel] }
}
