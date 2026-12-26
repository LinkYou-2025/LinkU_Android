package com.linku.core.designsystem.icon

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.designsystem.R

/**
 * 현재 Compose 리소스 환경에서 이 링크 저장 목적에 대응하는 아이콘을 읽습니다.
 * 선택 상태에 따른 강조와 클릭 처리는 아이콘을 표시하는 화면에서 결정합니다.
 */
val Purpose.iconPainter: Painter
    @Composable
    get() = painterResource(id = iconResId)

@get:DrawableRes
internal val Purpose.iconResId: Int
    get() = when (this) {
        Purpose.CAREER -> R.drawable.ic_purpose_career
        Purpose.CREATION_REFERENCE -> R.drawable.ic_purpose_creation_reference
        Purpose.INSIGHTS -> R.drawable.ic_purpose_insights
        Purpose.SIDE_PROJECT -> R.drawable.ic_purpose_side_project
        Purpose.STUDY -> R.drawable.ic_purpose_study
        Purpose.LATER_READING -> R.drawable.ic_purpose_later_reading
        Purpose.SELF_DEVELOPMENT -> R.drawable.ic_purpose_self_development
        Purpose.WORK -> R.drawable.ic_purpose_work
        Purpose.OTHERS -> R.drawable.ic_purpose_others
    }
