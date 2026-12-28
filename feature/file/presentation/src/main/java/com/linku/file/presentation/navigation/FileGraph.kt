package com.linku.file.presentation.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.LinkuRoute
import com.linku.file.presentation.FileScreen
import kotlinx.coroutines.flow.Flow

/**
 * 파일 탭을 내비게이션 그래프에 등록합니다.
 *
 * 다른 모듈의 화면으로 이동하는 동작과 앱 전역 UI 상태는 호출한 쪽이 넘겨주는 콜백으로 이어받습니다.
 *
 * @param appNavigator 다른 모듈의 화면으로 이동할 때 사용하는 [AppNavigator]
 * @param tabReselections 파일 탭이 선택된 상태에서 탭을 다시 누를 때마다 값을 보내는 흐름
 * @param consumeInitialLocation 처음 열 위치를 꺼내는 함수. 화면이 나타날 때 한 번 부르며, 정해진 위치가
 * 없으면 `null`을 받음
 * @param onFolderMenuExpandedChange 화면을 어둡게 덮는 폴더 메뉴의 펼침 변경 콜백. 화면을 떠날 때도
 * `false`를 전달함
 * @param onSearchOpen 검색 화면을 여는 함수
 */
fun NavGraphBuilder.fileGraph(
    appNavigator: AppNavigator,
    tabReselections: Flow<Unit>,
    consumeInitialLocation: () -> FileInitialLocation?,
    onFolderMenuExpandedChange: (Boolean) -> Unit,
    onSearchOpen: () -> Unit,
) {
    composable(LinkuRoute.FILE) {
        FileScreen(
            fileViewModel = hiltViewModel(),
            tabReselections = tabReselections,
            consumeInitialLocation = consumeInitialLocation,
            onFolderMenuExpandedChange = onFolderMenuExpandedChange,
            onLinkClick = appNavigator::navigateToLinkDetail,
            onSharedLinkClick = { link ->
                appNavigator.navigateToSharedLinkDetail(
                    title = link.title,
                    url = link.url,
                    imageUrl = link.linkuImageUrl,
                    tags = link.tags,
                    categoryId = link.categoryId,
                )
            },
            onSearchOpen = onSearchOpen,
        )
    }
}
