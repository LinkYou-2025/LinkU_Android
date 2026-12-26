package com.linku.file.presentation.ui.item.items

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.core.designsystem.theme.linkuColors
import com.linku.file.presentation.ui.item.BookMarkStar
import com.linku.file.presentation.ui.item.FolderItemLayout
import com.linku.file.presentation.ui.item.PencilIcon

@Composable
fun CategoryItemLayout(
    modifier: Modifier = Modifier,
    colorStyle: CategoryColorStyle,
    folder: FolderSimpleInfo,
    visibleBookmarked: Boolean = true,
    isEditMode: Boolean = false,
    onBookmark: () -> Unit
) {
    val colors = MaterialTheme.linkuColors

    FolderItemLayout(
        backgroundColor = colors.gray[200],
        color1 = colorStyle.color3,
        color2 = colorStyle.color2,
        color3 = colorStyle.color1,
        folderMaskBrush = CategoryColorStyle.DEFAULT.verticalGradient(),
        leftIcon = {},
        rightIcon = {
            if (visibleBookmarked) {
                if (isEditMode) {
                    Box(
                        modifier = Modifier
                    ) {
                        PencilIcon(colorStyle.color2)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .noRippleClickable {
                                onBookmark()
                            }
                    ) {
                        BookMarkStar(folder.isBookmarked)
                    }
                }
            }
        },
        textBackgroundColor = colorStyle.color4,
        folderName = folder.folderName,
        modifier = modifier
    )
}
