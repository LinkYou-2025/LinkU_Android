package com.linku.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.linku.MainAction
import com.linku.MainViewModel
import com.linku.core.navigation.key.FileKey
import com.linku.core.navigation.key.HomeKey
import com.linku.core.navigation.rememberNavigationEntries
import com.linku.curation.presentation.navigation.curationEntries
import com.linku.file.presentation.deeplink.invitationEntry
import com.linku.file.presentation.navigation.fileEntries
import com.linku.home.presentation.model.ClipboardLinkCandidate
import com.linku.home.presentation.navigation.homeEntries
import com.linku.link.presentation.navigation.linkEntries
import com.linku.login.presentation.navigation.loginEntries
import com.linku.mypage.presentation.navigation.myPageEntries
import com.linku.splash.presentation.navigation.splashEntry
import kotlinx.coroutines.launch

/**
 * 각 모듈의 화면을 모아 현재 화면을 그립니다.
 *
 * 화면과 화면의 ViewModel은 각 기능 모듈이 소유하고, 여기서는 모듈 사이를 잇는 이동과 앱 전역 상태 변경만
 * 콜백으로 연결합니다. 화면 등록은 스택이 바뀔 때만 다시 실행되므로 변하는 값은 람다로 넘깁니다.
 *
 * @param appState 화면 기록과 이동을 제공하는 [AppState]
 * @param viewModel 인증 상태와 닉네임, 보류한 요청을 제공하는 [MainViewModel]
 * @param clipboardCandidate 홈에서 안내할 클립보드 링크를 읽는 함수. 안내할 링크가 없으면 `null`을 돌려줌
 * @param onFolderMenuExpandedChange 파일 화면의 폴더 메뉴가 펼쳐지거나 접힐 때의 콜백
 * @param onSearchOpen 현재 탭의 검색 시트를 여는 함수
 */
@Composable
internal fun AppNavHost(
    appState: AppState,
    viewModel: MainViewModel,
    clipboardCandidate: () -> ClipboardLinkCandidate?,
    onFolderMenuExpandedChange: (Boolean) -> Unit,
    onSearchOpen: () -> Unit,
) {
    val navigator = appState.navigator

    // 로그인 결과를 처리하는 동안 초대가 로그인 화면을 덮어도 이동이 취소되지 않도록 화면 밖의 범위를 사용
    val loginSuccessScope = rememberCoroutineScope()

    // 홈과 큐레이션이 같은 기본 닉네임 정책을 쓰도록 한 곳에서 만듦
    val state by viewModel.state.collectAsStateWithLifecycle()
    val displayNickname: () -> String = { state.nickname.orEmpty().ifBlank { "링큐" } }

    val entries = rememberNavigationEntries(
        state = appState.navigation,
        entryProvider = entryProvider {
            splashEntry(
                onNavigateToHome = { openMainAfterLogin(appState, viewModel) },
                onNavigateToLogin = navigator::openLogin,
            )

            loginEntries(
                navigator = navigator,
                onLoginSuccess = {
                    loginSuccessScope.launch { openMainAfterLogin(appState, viewModel) }
                },
            )

            homeEntries(
                navigator = navigator,
                nickname = displayNickname,
                isNicknameLoading = { state.nickname == null },
                clipboardCandidate = clipboardCandidate,
                onHomeEntered = { viewModel.onAction(MainAction.OnHomeEnter) },
                onSearchOpen = onSearchOpen,
                searchConnection = { SearchConnection(appState, HomeKey) },
            )

            fileEntries(
                navigator = navigator,
                tabReselections = appState.fileTabReselections,
                consumeInitialLocation = viewModel::consumeFileInitialLocation,
                onFolderMenuExpandedChange = onFolderMenuExpandedChange,
                onSearchOpen = onSearchOpen,
                searchConnection = { SearchConnection(appState, FileKey) },
            )

            curationEntries(navigator = navigator, nickname = displayNickname)
            myPageEntries(navigator = navigator)
            linkEntries(navigator = navigator)

            invitationEntry(
                onOpenFile = { location ->
                    viewModel.onAction(MainAction.OnAuthenticated)
                    viewModel.onAction(MainAction.OnInvitationAccept(location))
                    navigator.acceptInvitation()
                },
                onLoginRequired = { token ->
                    viewModel.onAction(MainAction.OnInvitationPostpone(token))
                    navigator.openLogin()
                },
                onFailed = { isLoggedIn ->
                    if (isLoggedIn) {
                        viewModel.onAction(MainAction.OnAuthenticated)
                        navigator.returnHome()
                    } else {
                        navigator.openLogin()
                    }
                },
            )
        },
    )

    NavDisplay(
        entries = entries,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        predictivePopTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        onBack = { navigator.goBack() },
    )
}
