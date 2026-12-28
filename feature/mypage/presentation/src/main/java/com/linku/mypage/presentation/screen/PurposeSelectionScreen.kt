package com.linku.mypage.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.designsystem.icon.iconPainter
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.component.BrushText
import com.linku.mypage.presentation.component.CustomInfoSelectionContent
import com.linku.mypage.presentation.component.CustomInfoSelectionItem

@Composable
internal fun PurposeSelectionScreen(
    onBackClick: () -> Unit,
    initialSelected: Set<Purpose>,
    onNextClick: (Set<Purpose>) -> Unit
) {
    val colors = MaterialTheme.linkuColors

    val selectedItems = remember(initialSelected) {
        mutableStateListOf(*initialSelected.toTypedArray())
    }
    val hasChanges = selectedItems.toSet() != initialSelected

    CustomInfoSelectionContent(
        questionContent = {
            Column {
                BrushText(
                    text = "어떤 목적으로 링크를",
                    brush = colors.maincolor,
                    style = TextStyle(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                    )
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrushText(
                        text = "저장",
                        brush = colors.maincolor,
                        style = TextStyle(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    )

                    Text(
                        text = "하고 싶으신가요?",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.black
                    )
                }

                Text(
                    text = "모두 선택해주세요.",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.black
                )
            }
        },
        selectionContent = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(Purpose.entries) { purpose ->
                    val isSelected = purpose in selectedItems

                    CustomInfoSelectionItem(
                        text = purpose.displayName.replace("\n", " "),
                        iconPainter = purpose.iconPainter,
                        isSelected = isSelected,
                        onClick = {
                            if (isSelected) {
                                selectedItems.remove(purpose)
                            } else {
                                selectedItems.add(purpose)
                            }
                        }
                    )
                }
            }
        },
        buttonText = "다음",
        isButtonEnabled = hasChanges,
        onBackClick = onBackClick,
        onButtonClick = { onNextClick(selectedItems.toSet()) }
    )
}

@Preview(showBackground = true)
@Composable
fun PurposeSelectionScreenPreview() {
    ThemeProvider {
        PurposeSelectionScreen(
            onBackClick = {},
            initialSelected = emptySet(),
            onNextClick = {}
        )
    }
}
