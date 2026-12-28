package com.linku.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import com.linku.MainAction
import com.linku.MainViewModel
import com.linku.curation.presentation.navigation.curationGraph
import com.linku.file.presentation.deeplink.invitationGraph
import com.linku.file.presentation.navigation.fileGraph
import com.linku.home.presentation.model.ClipboardLinkCandidate
import com.linku.home.presentation.navigation.homeGraph
import com.linku.link.presentation.navigation.linkGraph
import com.linku.login.presentation.navigation.LoginRoute
import com.linku.login.presentation.navigation.loginGraph
import com.linku.mypage.presentation.navigation.myPageGraph

/**
 * 앱 최상위 내비게이션 호스트에 각 모듈의 그래프를 연결합니다.
 *
 * 그래프와 화면의 ViewModel은 각 기능 모듈이 소유하고, 이 호스트는 모듈 사이를 잇는 이동과 앱 전역 상태
 * 변경만 콜백으로 연결합니다. 그래프 빌더는 처음 한 번만 실행되므로 변하는 값은 람다로 받습니다.
 *
 * @param appState 내비게이션 상태를 제공하는 [AppState]
 * @param viewModel 인증 상태와 닉네임, 보류한 요청을 제공하는 [MainViewModel]
 * @param deepLinkHost https 앱 링크로 인식할 서버 호스트
 * @param clipboardCandidate 홈에서 안내할 클립보드 링크를 읽는 함수. 안내할 링크가 없으면 `null`을 돌려줌
 * @param onFolderMenuExpandedChange 파일 화면의 폴더 메뉴가 펼쳐지거나 접힐 때의 콜백
 * @param onSearchOpen 현재 탭의 검색 시트를 여는 함수
 */
@Composable
internal fun AppNavHost(
    appState: AppState,
    viewModel: MainViewModel,
    deepLinkHost: String,
    clipboardCandidate: () -> ClipboardLinkCandidate?,
    onFolderMenuExpandedChange: (Boolean) -> Unit,
    onSearchOpen: () -> Unit,
) {
    val navigator = appState.navigator
    val appNavigator = remember(appState) { AppNavigatorImpl(appState) }

    // 홈과 큐레이션이 같은 기본 닉네임 정책을 쓰도록 한 곳에서 만듭니다.
    val state by viewModel.state.collectAsStateWithLifecycle()
    val displayNickname: () -> String = { state.nickname.orEmpty().ifBlank { "링큐" } }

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
            navigateByNotification = appState::navigateToNotificationTarget,
        )

        loginGraph(
            route = LoginRoute.ROOT,
            onLoginSuccess = { loginScope ->
                handleLoginSuccess(
                    scope = loginScope,
                    navigator = navigator,
                    viewModel = viewModel,
                    navigateByNotification = appState::navigateToNotificationTarget,
                )
            },
        )

        homeGraph(
            navigator = navigator,
            appNavigator = appNavigator,
            nickname = displayNickname,
            isNicknameLoading = { state.nickname == null },
            clipboardCandidate = clipboardCandidate,
            onHomeEntered = { viewModel.onAction(MainAction.OnHomeEnter) },
            onSearchOpen = onSearchOpen,
        )

        fileGraph(
            appNavigator = appNavigator,
            tabReselections = appState.fileTabReselections,
            consumeInitialLocation = viewModel::consumeFileInitialLocation,
            onFolderMenuExpandedChange = onFolderMenuExpandedChange,
            onSearchOpen = onSearchOpen,
        )

        curationGraph(
            navigator = navigator,
            appNavigator = appNavigator,
            nickname = displayNickname,
        )

        myPageGraph(
            navigator = navigator,
            appNavigator = appNavigator,
        )

        linkGraph(navigator = navigator)

        invitationGraph(
            deepLinkHost = deepLinkHost,
            onOpenFile = { location ->
                viewModel.onAction(MainAction.OnAuthenticated)
                viewModel.onAction(MainAction.OnInvitationAccept(location))
                openFileFromInvitation(navigator)
            },
            onLoginRequired = { token ->
                viewModel.onAction(MainAction.OnInvitationPostpone(token))
                openLogin(navigator)
            },
            onFailed = { isLoggedIn ->
                if (isLoggedIn) {
                    viewModel.onAction(MainAction.OnAuthenticated)
                    openHome(navigator)
                } else {
                    openLogin(navigator)
                }
            },
        )
    }
}
