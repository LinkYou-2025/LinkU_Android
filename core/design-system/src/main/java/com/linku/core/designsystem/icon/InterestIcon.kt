package com.linku.core.designsystem.icon

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.linku.core.domain.model.auth.Interest
import com.linku.core.designsystem.R

/**
 * 현재 Compose 리소스 환경에서 이 관심사에 대응하는 아이콘을 읽습니다.
 * 선택 상태에 따른 강조와 클릭 처리는 아이콘을 표시하는 화면에서 결정합니다.
 */
val Interest.iconPainter: Painter
    @Composable
    get() = painterResource(id = iconResId)

@get:DrawableRes
internal val Interest.iconResId: Int
    get() = when (this) {
        Interest.BUSINESS -> R.drawable.ic_interest_business
        Interest.STARTUP -> R.drawable.ic_interest_startup
        Interest.INSIGHTS -> R.drawable.ic_interest_insights
        Interest.DESIGN -> R.drawable.ic_interest_design
        Interest.CURRENT_EVENTS -> R.drawable.ic_interest_current_events
        Interest.STUDY -> R.drawable.ic_interest_study
        Interest.IT -> R.drawable.ic_interest_it
        Interest.CAREER -> R.drawable.ic_interest_career
        Interest.COLLECT -> R.drawable.ic_interest_collect
        Interest.SOCIETY -> R.drawable.ic_interest_society
        Interest.WRITING -> R.drawable.ic_interest_writing
        Interest.PSYCHOLOGY -> R.drawable.ic_interest_psychology
    }
