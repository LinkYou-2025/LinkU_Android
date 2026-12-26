package com.linku.core.designsystem.theme.color

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color

/** 색상 단계를 키로 조회하는 읽기 전용 팔레트입니다. 같은 색도 서로 다른 단계를 가질 수 있습니다. */
@Stable
class ColorMap {
    private val map: Map<Int, Color>

    constructor(vararg entries: Pair<Int, Color>) {
        map = entries.toMap()
    }

    /** 정의되지 않은 단계는 [Color.Unspecified]를 반환합니다. */
    operator fun get(key: Int) = map[key] ?: Color.Unspecified
}
