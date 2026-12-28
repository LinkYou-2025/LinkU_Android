package com.linku.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.preset.NavigationBarStyle
import com.linku.core.designsystem.preset.navigationIconGradient
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.theme.linkuFont
import com.linku.navigation.LinkuNavigationItem

/**
 * 네 탭과 가운데 링크 추가 버튼으로 이루어진 하단 바입니다.
 *
 * 내용의 높이는 70dp이고, 흰 배경은 그 아래 시스템 내비게이션 바 뒤까지 이어집니다.
 *
 * @param currentLinkuNavigationItem 선택된 탭. 선택된 탭이 없으면 `null`
 * @param onNavigate 탭 클릭 콜백. 이미 선택된 탭을 눌러도 호출됨
 * @param onFABClick 링크 추가 버튼 클릭 콜백
 */
@Composable
fun LinkuNavigationBar(
    currentLinkuNavigationItem: LinkuNavigationItem?,
    onNavigate: (LinkuNavigationItem) -> Unit,
    onFABClick: () -> Unit,
) {

    // 내비게이션 바의 전체 레이아웃
    Row(
        modifier = Modifier

            // 화면의 가로 전체를 채움
            .fillMaxWidth()

            // 흰색 배경색
            .background(MaterialTheme.linkuColors.white)

            // 배경 안쪽에 적용해야 흰색이 시스템 내비게이션 바 뒤까지 이어짐
            .navigationBarsPadding()

            // Row의 양 옆에 여백을 줌
            .padding(horizontal = 8.dp)

            // 시스템 내비게이션 바를 뺀 내용의 높이
            .height(70.dp)

            // 탭들을 하나의 선택 그룹으로 묶음
            .selectableGroup()
    ) {

        // 가운데 링크 추가 버튼을 기준으로 앞쪽 탭: 홈, 파일
        listOf(LinkuNavigationItem.HOME, LinkuNavigationItem.FILE).forEach { item ->
            NavItem(
                item = item,
                selected = currentLinkuNavigationItem == item,
                onClick = { onNavigate(item) }
            )
        }

        // 링크 추가 버튼은 탭이 아니라 동작(링크 저장 화면 열기)이므로 탭 목록과 따로 둔다.
        // 다른 탭과 같은 폭(가중치 1f)을 차지하며 버튼을 가운데 정렬함.
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            LinkuNavigationBarFAB(onClick = onFABClick)
        }

        // 가운데 링크 추가 버튼을 기준으로 뒤쪽 탭: 큐레이션, 마이페이지
        listOf(LinkuNavigationItem.CURATION, LinkuNavigationItem.MY_PAGE).forEach { item ->
            NavItem(
                item = item,
                selected = currentLinkuNavigationItem == item,
                onClick = { onNavigate(item) }
            )
        }
    }
}

/**
 * 하단 바의 탭 하나를 아이콘과 이름으로 표시하는 컴포저블입니다.
 *
 * @param item 표시할 탭
 * @param selected 선택 여부. `true`면 아이콘과 이름에 메인 그라데이션을 적용
 * @param onClick 탭 클릭 콜백
 */
@Composable
private fun RowScope.NavItem(
    item: LinkuNavigationItem,
    selected: Boolean,
    onClick: () -> Unit,
) {

    val colors = MaterialTheme.linkuColors
    val isCuration = item == LinkuNavigationItem.CURATION
    val topPadding = NavigationBarStyle.topPadding(isCuration)
    val iconYOffset = NavigationBarStyle.iconOffsetY(isCuration)

    // 내비게이션 바 내 아이템 레이아웃

    Column(
        modifier = Modifier

            // 동일한 간격을 위해 같은 가중치 1f 부여
            .weight(1f)

            // 모든 탭의 누르는 영역을 하단 바의 내용 높이로 통일
            .fillMaxHeight()

            // 선택 상태와 탭 역할을 스크린 리더에 전달 (클릭 시 리플/박스 효과 없음)
            .selectable(
                selected = selected,
                interactionSource = null,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )

            // 위 아래 여백
            .padding(top = topPadding, bottom = 3.dp),

        // 가로 중앙 정렬
        horizontalAlignment = Alignment.CenterHorizontally,

        // 아이콘 이름이 위 아래 딱 붙게 배치
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        val size = NavigationBarStyle.displaySize(item.size, item.magnification)

        // 아이콘
        Icon(
            // LinkuNavigationItem의 icon 필드로 아이콘을 설정
            painter = painterResource(id = item.icon),

            // 탭의 이름을 글자로 읽으므로 아이콘은 따로 읽지 않음
            contentDescription = null,

            modifier = Modifier
                // 길이 지정
                .width(size.width)
                .height(size.height)

                // 큐레이션 로고 보정
                .offset(y = iconYOffset)

                // 선택된 아이템은 메인 그라데이션 색
                .navigationIconGradient(selected, colors),

            // 선택되지 않은 아이템은 기본 색
            tint = Color.Unspecified,
        )

        // 이름
        Text(
            text = item.title,

            style = NavigationBarStyle.label(selected, colors, MaterialTheme.linkuFont.font),
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Preview(name = "홈 선택")
@Composable
private fun LinkuNavigationBarHomePreview() {
    LinkuNavigationBarPreviewContent(currentTab = LinkuNavigationItem.HOME)
}

@Preview(name = "파일 선택")
@Composable
private fun LinkuNavigationBarFilePreview() {
    LinkuNavigationBarPreviewContent(currentTab = LinkuNavigationItem.FILE)
}

@Preview(name = "큐레이션 선택")
@Composable
private fun LinkuNavigationBarCurationPreview() {
    LinkuNavigationBarPreviewContent(currentTab = LinkuNavigationItem.CURATION)
}

@Preview(name = "마이 선택")
@Composable
private fun LinkuNavigationBarMyPagePreview() {
    LinkuNavigationBarPreviewContent(currentTab = LinkuNavigationItem.MY_PAGE)
}

@Preview(name = "선택된 탭 없음")
@Composable
private fun LinkuNavigationBarUnselectedPreview() {
    LinkuNavigationBarPreviewContent(currentTab = null)
}

/**
 * 상태별 프리뷰에서 함께 쓰는 하단 바입니다.
 *
 * @param currentTab 선택된 탭. 선택된 탭이 없으면 `null`
 */
@Composable
private fun LinkuNavigationBarPreviewContent(currentTab: LinkuNavigationItem?) {
    LinkuPreview {
        LinkuNavigationBar(
            currentLinkuNavigationItem = currentTab,
            onNavigate = {},
            onFABClick = {},
        )
    }
}
