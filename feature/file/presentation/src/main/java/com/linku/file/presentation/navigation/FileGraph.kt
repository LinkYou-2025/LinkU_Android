package com.linku.file.presentation.navigation

import androidx.navigation.NavGraphBuilder
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.LinkuRoute
import com.linku.file.presentation.FileApp
import com.linku.file.presentation.FileViewModel
import androidx.navigation.compose.composable

/**
 * 파일 탭을 내비게이션 그래프에 등록합니다.
 *
 * 다른 모듈의 화면으로 이동하는 동작과 앱 전역 UI 상태는 호출한 쪽이 넘겨주는 콜백으로 이어받습니다.
 *
 * @param appNavigator 다른 모듈의 화면으로 이동할 때 사용하는 [AppNavigator]
 * @param fileViewModel 파일 화면의 상태를 제공하는 [FileViewModel]
 * @param onSearchOpen 검색 화면을 여는 함수
 */
fun NavGraphBuilder.fileGraph(
    appNavigator: AppNavigator,
    fileViewModel: FileViewModel,
    onSearchOpen: () -> Unit,
) {
    composable(LinkuRoute.FILE) {
        FileApp(
            fileViewModel = fileViewModel,
            onNavigateToLinkDetail = appNavigator::navigateToLinkDetail,
            onNavigateToSharedLinkDetail = appNavigator::navigateToSharedLinkDetail,
            onSearchOpen = onSearchOpen,
        )
    }
}
