package com.linku.core.designsystem.icon

import androidx.annotation.DrawableRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.designsystem.R
import com.linku.core.designsystem.theme.linkuColors

/** 전용 이미지가 없는 [AlarmType.ALL]은 현재 테마의 흰색으로 채웁니다. */
val AlarmType.iconPainter: Painter
    @Composable get() = iconResId?.let { painterResource(it) }
        ?: ColorPainter(MaterialTheme.linkuColors.white)

@get:DrawableRes
internal val AlarmType.iconResId: Int?
    get() = when (this) {
        AlarmType.CURATION -> R.drawable.ic_curation_alarm
        AlarmType.FOLDER -> R.drawable.ic_folder
        AlarmType.NOTICE -> R.drawable.ic_notice_home_alarm
        AlarmType.LINK -> R.drawable.ic_link
        else -> null
    }
