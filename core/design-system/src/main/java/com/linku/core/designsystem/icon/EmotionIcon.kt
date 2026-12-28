package com.linku.core.designsystem.icon

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.linku.core.domain.model.link.EmotionType
import com.linku.core.designsystem.R

/** 홈 요약과 링크 수정 목록에서 사용하는 기본 감정 아이콘입니다. */
val EmotionType.iconPainter: Painter
    @Composable get() = painterResource(iconResId)

/** 링크 저장 화면의 흰색 외곽선이 없는 감정 아이콘입니다. */
val EmotionType.borderlessIconPainter: Painter
    @Composable get() = painterResource(borderlessIconResId)

/** 홈에서 다른 감정이 선택된 경우에 사용하는 회색 원본입니다. */
val EmotionType.grayIconPainter: Painter
    @Composable get() = painterResource(grayIconResId)

@get:DrawableRes
internal val EmotionType.iconResId: Int
    get() = when (this) {
        EmotionType.JOY -> R.drawable.ic_joy
        EmotionType.CALM -> R.drawable.ic_calm
        EmotionType.EXCITE -> R.drawable.ic_excite
        EmotionType.SAD -> R.drawable.ic_sad
        EmotionType.IRRITATION -> R.drawable.ic_irritation
        EmotionType.ANGER -> R.drawable.ic_anger
    }

@get:DrawableRes
internal val EmotionType.borderlessIconResId: Int
    get() = when (this) {
        EmotionType.JOY -> R.drawable.ic_joy_noborder
        EmotionType.CALM -> R.drawable.ic_calm_noborder
        EmotionType.EXCITE -> R.drawable.ic_excite_noborder
        EmotionType.SAD -> R.drawable.ic_sad_noborder
        EmotionType.IRRITATION -> R.drawable.ic_irritation_noborder
        EmotionType.ANGER -> R.drawable.ic_anger_noborder
    }

@get:DrawableRes
internal val EmotionType.grayIconResId: Int
    get() = when (this) {
        EmotionType.JOY -> R.drawable.ic_joy_gray
        EmotionType.CALM -> R.drawable.ic_calm_gray
        EmotionType.EXCITE -> R.drawable.ic_excite_gray
        EmotionType.SAD -> R.drawable.ic_sad_gray
        EmotionType.IRRITATION -> R.drawable.ic_irritation_gray
        EmotionType.ANGER -> R.drawable.ic_anger_gray
    }
