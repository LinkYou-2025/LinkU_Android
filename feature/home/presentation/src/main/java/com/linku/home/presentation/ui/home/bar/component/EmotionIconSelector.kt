package com.linku.home.presentation.ui.home.bar.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.linku.core.domain.model.link.EmotionType
import com.linku.core.designsystem.icon.grayIconPainter
import com.linku.core.designsystem.icon.iconPainter
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.theme.selection.emotionIconFrame

@Composable
fun EmotionIconSelector(
    selectedEmotionId: Long?,
    onEmotionChange: (Long?) -> Unit
) {
    val colors = MaterialTheme.linkuColors

    val hasSelection = selectedEmotionId != null

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        EmotionType.entries.forEach { emotion ->
            val id = emotion.value
            val isSelected = selectedEmotionId == id
            val isDimmed = hasSelection && !isSelected

            Box(
                modifier = Modifier
                    .emotionIconFrame(colors, isSelected)
                    .noRippleClickable {
                        onEmotionChange(if (isSelected) null else id)
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = if (isDimmed) emotion.grayIconPainter else emotion.iconPainter,
                    contentDescription = null,
                    modifier = Modifier.size(35.dp)
                )
            }

            Spacer(modifier = Modifier.width(7.dp))
        }
    }
}

@Preview
@Composable
fun PreviewEmotionSelector() {
    var selected by remember { mutableStateOf<Long?>(1L) }

    EmotionIconSelector(
        selectedEmotionId = selected,
        onEmotionChange = { selected = it }
    )
}