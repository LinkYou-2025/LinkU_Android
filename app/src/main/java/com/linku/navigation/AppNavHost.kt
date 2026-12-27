package com.linku.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import com.linku.AppViewModels
import com.linku.curation.presentation.navigation.curationGraph
import com.linku.file.presentation.deeplink.openDeepLinkGraph
import com.linku.file.presentation.navigation.fileGraph
import com.linku.home.presentation.navigation.homeGraph
import com.linku.link.presentation.navigation.linkGraph
import com.linku.login.presentation.navigation.LoginRoute
import com.linku.login.presentation.navigation.loginGraph
import com.linku.mypage.presentation.navigation.myPageGraph

/**
 * 앱 최상위 내비게이션 호스트에 각 모듈의 그래프를 연결합니다.
 *
 * 그래프는 각 기능 모듈이 소유하고, 이 호스트는 모듈 사이를 잇는 이동과 앱 전역 상태 변경만
 * 콜백으로 연결합니다.
 *
 * @param appState 내비게이션 상태를 제공하는 [AppState]
 * @param viewModels 그래프들이 공유하는 [AppViewModels]
 * @param deepLinkHost https 앱 링크로 인식할 서버 호스트
 */
@Composable
internal fun AppNavHost(
    appState: AppState,
    viewModels: AppViewModels,
    deepLinkHost: String,
) {
    val context = LocalContext.current
    val navigator = appState.navigator

    val viewModel = viewModels.main
    val homeViewModel = viewModels.home
    val linkViewModel = viewModels.link
    val fileViewModel = viewModels.file
    val searchViewModel = viewModels.search
    val deepLinkViewModel = viewModels.deepLink

    // 닉네임 최상단 뒤치(사용하는 스크린)
    val nickname by viewModel.nickname.collectAsStateWithLifecycle()
    val isNicknameLoading by viewModel.isNicknameLoading.collectAsStateWithLifecycle()

    // 홈과 큐레이션이 같은 기본 닉네임 정책을 쓰도록 한 곳에서 만듭니다.
    val appNavigator = remember(appState, linkViewModel) {
        AppNavigatorImpl(appState, linkViewModel)
    }

    val displayNickname: () -> String = { nickname.orEmpty().ifBlank { "링큐" } }

    NavHost(
        navController = navigator,
        startDestination = AppRoute.SPLASH,
        modifier = Modifier.fillMaxSize(),
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {
        splashGraph(
            navigator = navigator,
            viewModel = viewModel,
            homeViewModel = homeViewModel,
            navigateByNotification = appState::navigateToNotificationTarget,
        )

        loginGraph(
            route = LoginRoute.ROOT,
            onLoginSuccess = { loginScope, reopenLogin ->
                handleLoginSuccess(
                    scope = loginScope,
                    context = context,
                    navigator = navigator,
                    viewModel = viewModel,
                    fileViewModel = fileViewModel,
                    deepLinkViewModel = deepLinkViewModel,
                    navigateByNotification = appState::navigateToNotificationTarget,
                    reopenLogin = reopenLogin,
                )
            },
        )

        homeGraph(
            navigator = navigator,
            appNavigator = appNavigator,
            homeViewModel = homeViewModel,
            nickname = displayNickname,
            isNicknameLoading = { isNicknameLoading },
            onHomeEntered = viewModel::checkAndShowPushAlarmDialog,
            onSearchOpen = searchViewModel::openSearch,
            onDeleteLink = { userLinkuId, onSuccess, onFailed ->
                linkViewModel.deleteLink(
                    userLinkuId = userLinkuId,
                    onSucceed = onSuccess,
                    onFailed = onFailed,
                )
            },
        )

        fileGraph(
            appNavigator = appNavigator,
            fileViewModel = fileViewModel,
            onSearchOpen = searchViewModel::openSearch,
        )

        // 큐레이션 파트 리팩토링 적용
        curationGraph(
            navigator = navigator,
            appNavigator = appNavigator,
            // 그래프 빌더는 최초 1회만 실행되므로 값이 아닌 람다로 넘겨 매번 최신 nickname을 읽게 함.
            nickname = displayNickname,
        )

        myPageGraph(
            navigator = navigator,
            appNavigator = appNavigator,
            myPageViewModel = viewModels.myPage,
            onLogoutToLogin = {
                handleLogoutToLogin(
                    navigator = navigator,
                    viewModel = viewModel,
                    homeViewModel = homeViewModel,
                    searchViewModel = searchViewModel,
                    deepLinkViewModel = deepLinkViewModel,
                    fileViewModel = fileViewModel,
                )
            },
            onDeleteLink = { userLinkuId, onSuccess, onFailed ->
                linkViewModel.deleteLink(
                    userLinkuId = userLinkuId,
                    onSucceed = {
                        // AI 목록에서 삭제한 링크가 홈의 최근 링크에도 남지 않도록
                        // 홈 캐시를 같은 식별자로 즉시 정리한 뒤 화면 성공 처리를 알립니다.
                        homeViewModel.onLinkDeleted(userLinkuId)
                        onSuccess()
                    },
                    onFailed = onFailed,
                )
            },
        )

        linkGraph(
            navigator = navigator,
            linkViewModel = linkViewModel,
            // 수집한 값은 한 프레임 늦을 수 있어 현재 상태를 바로 읽음
            selectedSharedLink = { fileViewModel.state.value.shared.selectedLink },
            onLinkUpdated = homeViewModel::loadRecentLinks,
            onLinkDeleted = homeViewModel::refreshHomeData,
        )

        openDeepLinkGraph(
            deepLinkHost = deepLinkHost,
            navigator = navigator,
            hasValidSession = viewModel::hasValidRefreshToken,
            fileViewModel = fileViewModel,
            deepLinkViewModel = deepLinkViewModel,
        )
    }
}
