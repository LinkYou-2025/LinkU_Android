package com.linku

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.linku.component.LinkuNavigationBar
import com.linku.core.designsystem.preset.OverlayScrim
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.util.LocalScaffoldBackgroundReporter
import com.linku.core.designsystem.util.LocalStatusBarDarkIcons
import com.linku.core.designsystem.util.SystemBarIcons
import com.linku.navigation.LinkuNavigationItem

/**
 * 모든 화면을 감싸는 앱의 틀입니다.
 *
 * 하단 바와 시스템 바 아이콘 색, 하단 바까지 덮는 표시만 담당하고 상태를 직접 읽지 않습니다.
 *
 * @param currentTab 현재 화면이 속한 탭. 탭에 속하지 않으면 `null`
 * @param showNavigationBar 하단 바 표시 여부
 * @param statusBarDarkIcons 상태 바 아이콘의 기본색. `true`면 검은색. 화면이 [LocalStatusBarDarkIcons]로
 * 잠깐 바꿀 수 있음
 * @param navigationBarDarkIcons 시스템 내비게이션 바 아이콘의 색. `true`면 검은색
 * @param dimmed 화면과 하단 바를 함께 어둡게 덮을지 여부
 * @param onTabClick 탭 클릭 콜백. 이미 선택된 탭을 눌러도 호출됨
 * @param onAddClick 가운데 추가 버튼 클릭 콜백
 * @param overlay 하단 바까지 덮으며 화면 전체 위에 그릴 내용. ex) 검색 시트
 * @param content 하단 바를 뺀 영역에 그릴 화면
 */
@Composable
internal fun AppScaffold(
    currentTab: LinkuNavigationItem?,
    showNavigationBar: Boolean,
    statusBarDarkIcons: Boolean,
    navigationBarDarkIcons: Boolean,
    dimmed: Boolean,
    onTabClick: (LinkuNavigationItem) -> Unit,
    onAddClick: () -> Unit,
    overlay: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    // 기본색이 바뀌면 새 상태 객체를 만들어, 이전 화면의 onDispose가 되돌린 값이
    // 현재 화면의 아이콘 색을 덮어쓰지 못하게 함
    val statusBarDarkIconsState = remember(statusBarDarkIcons) {
        mutableStateOf(statusBarDarkIcons)
    }

    // 화면이 보고한 배경색. 시스템 내비게이션 바 뒤의 여백에 비침
    var containerColor by remember { mutableStateOf(Color.White) }

    SystemBarIcons(
        statusBarDarkIcons = statusBarDarkIconsState.value,
        navigationBarDarkIcons = navigationBarDarkIcons,
    )

    CompositionLocalProvider(
        LocalStatusBarDarkIcons provides statusBarDarkIconsState,
        LocalScaffoldBackgroundReporter provides { containerColor = it },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
                    if (showNavigationBar) {
                        LinkuNavigationBar(
                            currentLinkuNavigationItem = currentTab,
                            onNavigate = onTabClick,
                            onFABClick = onAddClick,
                        )
                    }
                },
                containerColor = containerColor,
                contentWindowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                ),
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    content()
                }
            }

            // Scaffold의 본문에 그리면 하단 바를 덮지 못하므로 바깥에 그림
            if (dimmed) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(OverlayScrim)
                )
            }

            overlay()
        }
    }
}

@Preview(name = "하단 바 있음")
@Composable
private fun AppScaffoldPreview() {
    AppScaffoldPreviewContent(currentTab = LinkuNavigationItem.HOME)
}

@Preview(name = "하단 바 없음")
@Composable
private fun AppScaffoldWithoutNavigationBarPreview() {
    AppScaffoldPreviewContent(currentTab = null)
}

@Preview(name = "폴더 메뉴로 어두워진 상태")
@Composable
private fun AppScaffoldDimmedPreview() {
    AppScaffoldPreviewContent(currentTab = LinkuNavigationItem.FILE, dimmed = true)
}

/**
 * 상태별 프리뷰에서 함께 쓰는 틀입니다.
 *
 * @param currentTab 선택된 탭. `null`이면 하단 바를 숨김
 * @param dimmed 화면과 하단 바를 함께 어둡게 덮을지 여부
 */
@Composable
private fun AppScaffoldPreviewContent(
    currentTab: LinkuNavigationItem?,
    dimmed: Boolean = false,
) {
    LinkuPreview {
        AppScaffold(
            currentTab = currentTab,
            showNavigationBar = currentTab != null,
            statusBarDarkIcons = true,
            navigationBarDarkIcons = true,
            dimmed = dimmed,
            onTabClick = {},
            onAddClick = {},
            overlay = {},
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = currentTab?.title ?: "하위 화면")
            }
        }
    }
}
