package com.linku.core.designsystem.card

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.component.LinkCardStyle
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.R

/**
 * [LinkCardItem] 내부에 삭제 메뉴를 표시합니다. 삭제 실행과 메뉴 닫기는 호출 화면이 담당합니다.
 *
 * @param onDeleteClick 삭제 메뉴를 눌렀을 때 실행할 콜백입니다. 기본 동작은 없습니다.
 * @param modifier 메뉴의 크기와 배치를 조정하는 수정자입니다.
 */
@Composable
internal fun DeleteLinkItemModal(
    onDeleteClick: () -> Unit = { },
    modifier: Modifier
) {
    val colors = MaterialTheme.linkuColors

    val shape = LinkCardStyle.deleteMenuShape

    Column(
        modifier = modifier
            .width(120.dp)
            .dropShadow(
                shape = shape,
                shadow = LinkCardStyle.deleteMenuShadow(colors)
            )
            .clip(shape)
            .background(colors.white)
            .padding(horizontal = 15.dp, vertical = 10.dp)
            .noRippleClickable { onDeleteClick() }
    ) {
        Text(
            text = stringResource(R.string.link_card_delete_action),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = colors.gray[800],
            modifier = Modifier.width(90.dp)
        )
    }
}

/** 피그마 명세에 맞춘 링크 삭제 메뉴를 미리 확인합니다. */
@Preview(showBackground = false)
@Composable
fun PreviewDeleteLinkItemModal() {
    ThemeProvider {
        DeleteLinkItemModal(
            onDeleteClick = { },
            modifier = Modifier
        )
    }
}
