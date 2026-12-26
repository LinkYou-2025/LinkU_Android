package com.linku.mypage.presentation.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.domain.model.auth.Interest
import com.linku.core.designsystem.icon.iconPainter
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.theme.selection.CustomInfoSelectionStyle

/**
 * 맞춤정보 항목의 아이콘, 선택 상태, 체크 표시를 한 행으로 표시합니다.
 *
 * @param text 사용자에게 표시할 항목 이름
 * @param iconPainter 항목 종류에 대응하는 아이콘 Painter
 * @param isSelected 현재 항목의 선택 여부
 * @param onClick 항목을 눌렀을 때 실행할 콜백
 */
@Composable
fun CustomInfoSelectionItem(
    text: String,
    iconPainter: Painter,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.linkuColors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CustomInfoSelectionStyle.shape)
            .border(
                width = 1.dp,
                color = CustomInfoSelectionStyle.borderColor(colors, isSelected),
                shape = CustomInfoSelectionStyle.shape
            )
            .background(CustomInfoSelectionStyle.backgroundColor(colors, isSelected))
            .noRippleClickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = iconPainter,
            contentDescription = null,
            modifier = Modifier.size(CustomInfoSelectionStyle.iconSize)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
            color = colors.black,
            modifier = Modifier.weight(1f)
        )

        Image(
            painter = painterResource(CustomInfoSelectionStyle.checkIcon(isSelected)),
            contentDescription = null,
            modifier = Modifier.size(CustomInfoSelectionStyle.iconSize)
        )
    }
}

@Preview(showBackground = false)
@Composable
fun PreviewCustomInfoSelectionItem() {
    ThemeProvider {
        CustomInfoSelectionItem(
            text = "비즈니스/마케팅",
            iconPainter = Interest.BUSINESS.iconPainter,
            isSelected = true,
            onClick = {}
        )
    }
}
