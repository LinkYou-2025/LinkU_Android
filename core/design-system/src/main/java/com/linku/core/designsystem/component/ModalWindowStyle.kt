package com.linku.core.designsystem.component

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** 단일·이중 동작 모달에 공통으로 적용하는 창과 버튼의 규격입니다. */
object ModalWindowStyle {
    /** 부모가 전달하는 최소 너비 제약과 함께 적용할 상한입니다. */
    val maxWidth = 372.dp
    val shape = RoundedCornerShape(22.dp)
    val buttonShape = RoundedCornerShape(14.dp)
    val buttonVerticalPadding = 14.dp

    /** 로고를 생략하는 시안 자체의 상단 여백을 유지합니다. */
    fun topPadding(showLogo: Boolean) = if (showLogo) 19.dp else 64.5.dp
}
