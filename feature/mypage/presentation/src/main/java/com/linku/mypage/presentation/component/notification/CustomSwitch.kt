package com.linku.mypage.presentation.component.notification

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.preset.NotificationSwitchStyle
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.linkuColors

@Composable
fun CustomSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(NotificationSwitchStyle.size.width)
            .height(NotificationSwitchStyle.size.height)
            .graphicsLayer {
                shadowElevation = NotificationSwitchStyle.elevation.toPx()
                shape = NotificationSwitchStyle.shape
                clip = false
            }
            .clip(NotificationSwitchStyle.shape)
            .background(NotificationSwitchStyle.track(checked, MaterialTheme.linkuColors))
            .noRippleClickable { onCheckedChange(!checked) }
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(NotificationSwitchStyle.thumbSize)
                .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                .graphicsLayer {
                    shadowElevation = NotificationSwitchStyle.elevation.toPx()
                    shape = CircleShape
                    clip = false
                }
                .clip(CircleShape)
                .background(NotificationSwitchStyle.thumbColor)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CustomSwitchCheckedPreview() {
    LinkuPreview {
        CustomSwitch(
            checked = true,
            onCheckedChange = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CustomSwitchUncheckedPreview() {
    LinkuPreview {
        CustomSwitch(
            checked = false,
            onCheckedChange = {}
        )
    }
}
