package com.linku.component

import com.linku.R as AppR
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.linku.core.designsystem.R
import com.linku.core.designsystem.preset.NavigationBarStyle
import com.linku.core.designsystem.preset.navigationIconGradient
import com.linku.core.designsystem.theme.linkuColors

/**
 * 하단 바 가운데에 들어가는 링크 추가 버튼입니다.
 *
 * @param onClick 버튼 클릭 콜백. 링크 저장 화면을 엶
 */
@Composable
fun LinkuNavigationBarFAB(
    onClick: () -> Unit,
){
    // 클릭 상태를 추적하는 인스턴스
    val interactionSource = remember { MutableInteractionSource() }

    // 클릭된 상태를 받는 Boolean
    val isPressed by interactionSource.collectIsPressedAsState()
    val colors = MaterialTheme.linkuColors

    // 링크 추가 버튼
    Box(
        modifier = Modifier
            .width(NavigationBarStyle.addButtonSize.width)
            .height(NavigationBarStyle.addButtonSize.height)

            // 둥근 모서리에 Gray100 색을 적용한 배경
            .background(
                color = colors.gray[100],
                shape = NavigationBarStyle.addButtonShape
            )

            // 클릭 시 링크 추가 페이지로 이동 (리플 효과 없음)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),

        contentAlignment = Alignment.Center,
    ) {
        // 더하기 아이콘
        Icon(
            painter = painterResource(id = R.drawable.ic_plus_shell_add_link),

            // 글자가 없는 버튼이라 아이콘의 설명을 버튼의 이름으로 읽음
            contentDescription = stringResource(AppR.string.navigation_add_link),

            modifier = Modifier.size(NavigationBarStyle.addIconSize)

                // 전체의 20/57 넓이를 차지
                .fillMaxSize(NavigationBarStyle.addIconFraction)

                .navigationIconGradient(isPressed, colors),

            // 아이콘 Gray400으로 색칠
            tint = colors.gray[400],
        )
    }
}

@Preview
@Composable
private fun PreviewLinkuNavigationBarFAB(){
    LinkuNavigationBarFAB{}
}