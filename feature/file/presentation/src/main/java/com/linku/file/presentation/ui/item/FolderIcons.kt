package com.linku.file.presentation.ui.item

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.linku.core.designsystem.R
import com.linku.core.designsystem.modifier.gradientTint
import com.linku.core.designsystem.preset.BookmarkStarInnerShadow
import com.linku.core.designsystem.preset.BookmarkStarShape
import com.linku.core.designsystem.theme.linkuColors

// 공유 폴더 사람 아이콘
@Composable
internal fun ShareFolderIcon(
    tint: Color
) {
    Icon(
        tint = tint,
        painter = painterResource(R.drawable.shared_folder_person_icon),
        contentDescription = null,
    )
}

// 잠금 폴더 자물쇠 아이콘
@Composable
internal fun LockFolderIcon(
    tint: Color
) {
    Icon(
        tint = tint,
        painter = painterResource(R.drawable.lock_icon),
        contentDescription = null,
    )
}

// 수정 연필 아이콘
@Composable
internal fun PencilIcon(
    tint: Color
) {
    Icon(
        tint = tint,
        painter = painterResource(R.drawable.edit_pencil_icon),
        contentDescription = null,
    )
}

/**
 * 북마크 상태에 맞는 색상과 Figma 안쪽 그림자를 적용한 별 아이콘을 그린다.
 *
 * @param isBookmarked 북마크된 폴더이면 `true`, 아니면 `false`
 */
@Composable
internal fun BookMarkStar(
    isBookmarked: Boolean
) {
    val colors = MaterialTheme.linkuColors
    val modifier = if (isBookmarked) {
        Modifier.gradientTint(colors.maincolor, blendMode = BlendMode.SrcAtop)
    } else Modifier
    Box {
        Icon(
            tint = colors.white,
            painter = painterResource(R.drawable.bookmark_star_icon),
            modifier = modifier,
            contentDescription = null,
        )
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .innerShadow(
                    shape = BookmarkStarShape,
                    shadow = BookmarkStarInnerShadow,
                ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FolderIconsTest() {
    val colors = MaterialTheme.linkuColors
    Column {
        ShareFolderIcon(colors.blue[300])
        LockFolderIcon(colors.purple[200])
        PencilIcon(colors.gray[800])
        BookMarkStar(true)
    }
}
