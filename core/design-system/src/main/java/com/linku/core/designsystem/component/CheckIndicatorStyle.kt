package com.linku.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.theme.color.ThemeColorScheme

/**
 * 체크 표시의 외곽 크기와 모양, 아이콘 크기 및 상태별 색상 규격입니다.
 * 선택 여부는 호출부가 결정하고 색상은 현재 공급받은 테마에서 읽습니다.
 */
enum class CheckIndicatorStyle(
    val containerSize: Dp,
    val shape: RoundedCornerShape,
    val markSize: DpSize,
) {
    /** 기본형은 비선택 상태에서도 회색 배경 위에 체크 표시를 유지합니다. */
    Filled(18.dp, RoundedCornerShape(5.dp), DpSize(11.dp, 8.dp)),

    /** 비선택 상태를 흰색 배경과 회색 테두리로 표시합니다. */
    Outlined(20.dp, RoundedCornerShape(6.dp), DpSize(12.dp, 9.dp));

    /** 비선택 상태일 때는 기본형에만 체크 아이콘을 표시합니다. */
    fun showsMark(checked: Boolean): Boolean = checked || this == Filled

    /** 선택하면 두 스타일 모두 같은 강조색을 사용합니다. */
    fun containerColor(checked: Boolean, colors: ThemeColorScheme): Color = when {
        checked -> colors.purple[200]
        this == Filled -> colors.gray[300]
        else -> colors.white
    }

    /** 테두리는 선택되지 않은 [Outlined]에만 적용합니다. */
    fun border(checked: Boolean, colors: ThemeColorScheme): BorderStroke? =
        if (!checked && this == Outlined) BorderStroke(1.dp, colors.gray[200]) else null
}
