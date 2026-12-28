package com.linku.home.presentation.ui.home.bar.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.linku.core.domain.model.link.Situation
import com.linku.core.domain.model.link.SituationOptions
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.preset.TaskChipStyle
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.theme.linkuFont
import com.linku.core.designsystem.component.BrushText

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskSelector(
    selectedTask: Long?,
    onTaskChange: (Long?) -> Unit,
    situations: List<Situation>,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            space = 10.dp,
            alignment = Alignment.CenterHorizontally
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 4
    ) {
        situations.forEach { situation ->
            val situationId = situation.id.value
            val isSelected = selectedTask == situationId

            TaskChip(
                text = situation.tagName,
                selected = isSelected,
                onClick = {
                    onTaskChange(
                        if (isSelected) null else situationId
                    )
                }
            )
        }
    }
}

@Composable
private fun TaskChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.linkuColors

    BoxChip(
        selected = selected,
        onClick = onClick
    ) {
        val label = TaskChipStyle.label(selected, colors, MaterialTheme.linkuFont.font)
        if (selected) {
            BrushText(
                text = text,
                brush = colors.maincolor,
                style = label,
            )
        } else {
            Text(
                text = text,
                style = label
            )
        }
    }
}

@Composable
private fun BoxChip(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.linkuColors

    Box(
        modifier = Modifier
            .clip(TaskChipStyle.shape)
            .then(
                if (selected) {
                    Modifier.background(brush = colors.backgroundmaincolor, shape = TaskChipStyle.shape)
                } else {
                    Modifier.background(color = colors.gray[100], shape = TaskChipStyle.shape)
                }
            )
            .then(
                if (selected) Modifier.border(
                    width = 1.dp,
                    brush = colors.maincolor,
                    shape = TaskChipStyle.shape
                ) else Modifier
            )
            .noRippleClickable(onClick = onClick)
            .padding(horizontal = TaskChipStyle.horizontalPadding, vertical = TaskChipStyle.verticalPadding)
    ) {
        content()
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewTaskSelector() {
    var selected by remember { mutableStateOf<Long?>(null) }

    TaskSelector(
        selectedTask = selected,
        onTaskChange = { selected = it },
        situations = SituationOptions.situationsFor(jobId = 2L)
    )
}
