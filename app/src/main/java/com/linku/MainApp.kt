package com.linku

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import com.linku.core.designsystem.alarm.AlarmAllowDialog
import com.linku.core.navigation.key.FileKey
import com.linku.core.navigation.key.InvitationKey
import com.linku.core.navigation.key.LinkDetailKey
import com.linku.navigation.AppNavHost
import com.linku.navigation.DoubleBackToExitIfTop
import com.linku.navigation.LinkuNavigationItem
import com.linku.navigation.MainEventEffect
import com.linku.navigation.NetworkConnectionEffect
import com.linku.navigation.NicknameRefreshEffect
import com.linku.navigation.RestoredSessionEffect
import com.linku.navigation.SharedUrlEffect
import com.linku.navigation.rememberAppState
import com.linku.navigation.rememberClipboardCandidate
import com.linku.navigation.showsNavigationBar
import com.linku.navigation.systemBarIconPolicyOf
import com.linku.search.presentation.SearchBackHandler
import com.linku.search.presentation.SearchOverlay
import com.linku.search.presentation.model.SearchAction

/**
 * 앱 전역 상태와 화면 틀, 내비게이션 호스트를 조립하는 앱의 합성 루트입니다.
 *
 * 화면 기록은 [com.linku.navigation.AppState], 화면 틀은 [AppScaffold], 화면 연결은 [AppNavHost],
 * 앱 전역 효과는 각 Effect 함수가 맡습니다. 이 함수는 상태를 읽어 각각에 넘깁니다.
 *
 * 테마는 호출한 Activity가 이 함수를 감싸 제공합니다.
 *
 * @param viewModel 앱 전역 상태와 세션, 일회성 이벤트를 제공하는 [MainViewModel]
 * @param startKey 앱을 새로 시작할 때 처음 보일 화면. 복원할 기록이 있으면 쓰지 않음
 * @param newInvitation 앱을 쓰는 중에 받은 초대. 받은 초대가 없으면 `null`
 * @param onInvitationOpen [newInvitation]의 화면을 연 뒤의 콜백. 같은 초대를 다시 열지 않도록 값을 비워야 함
 */
@Composable
fun MainApp(
    viewModel: MainViewModel,
    startKey: NavKey,
    newInvitation: InvitationKey?,
    onInvitationOpen: () -> Unit,
) {
    var showPushAlarmDialog by rememberSaveable { mutableStateOf(false) }

    NetworkConnectionEffect(viewModel)

    LaunchedEffect(Unit) {
        viewModel.onAction(MainAction.OnAppStart)
    }

    val appState = rememberAppState(startKey)
    val navigation = appState.navigation

    RestoredSessionEffect(appState, viewModel)

    // 새 초대를 받을 때마다 실행
    LaunchedEffect(newInvitation) {
        if (newInvitation != null) {
            appState.navigator.openInvitation(newInvitation)
            onInvitationOpen()
        }
    }

    val clipboardCandidate = rememberClipboardCandidate(viewModel)
    NicknameRefreshEffect(appState, viewModel)
    SharedUrlEffect(appState, viewModel)
    MainEventEffect(
        appState = appState,
        viewModel = viewModel,
        onShowPushAlarmDialog = { showPushAlarmDialog = true },
    )

    DoubleBackToExitIfTop(appState)

    // 다이알로그를 보여줘야 하면 출력.
    if (showPushAlarmDialog) {
        AlarmAllowDialog(
            onDismissRequest = {
                showPushAlarmDialog = false
                viewModel.onAction(MainAction.OnPushAlarmDeny)
            },
            onConfirmation = {
                showPushAlarmDialog = false
                viewModel.onAction(MainAction.OnPushAlarmAllow) // 성공/실패 토스트는 VM이 쏨
            }
        )
    }

    val currentTab = LinkuNavigationItem.entries.first { item -> item.key == navigation.currentTab }
    val systemBarIcons = systemBarIconPolicyOf(navigation.currentKey)

    // 검색 시트는 하단 바까지 덮어야 해서 여기서 그리지만, 상태는 검색을 연 탭의 것을 사용
    val searchHost = appState.searchHost

    var isFolderMenuExpanded by remember { mutableStateOf(false) }

    AppScaffold(
        currentTab = currentTab,
        showNavigationBar = showsNavigationBar(navigation.currentKey),
        statusBarDarkIcons = systemBarIcons.statusBarDarkIcons,
        navigationBarDarkIcons = systemBarIcons.navigationBarDarkIcons,
        dimmed = navigation.currentKey == FileKey && isFolderMenuExpanded,
        onTabClick = { item ->
            // 다른 탭을 선택한 경우에만 탭 내비게이션을 수행한다.
            if (currentTab != item) {
                appState.navigator.selectTab(item.key)
            } else if (item == LinkuNavigationItem.FILE) {
                // 파일 화면이 보던 하위 위치에서 상위 폴더 목록으로 되돌아가게 한다.
                appState.notifyFileTabReselected()
            }
        },
        onAddClick = { appState.navigator.openSaveLink() },
        overlay = {
            // 홈과 파일은 검색 시트를 열기만 요청하고, 시트의 상태와 표시는 여기 한 곳에서 다룸
            if (searchHost != null) {
                // 탭마다 입력하던 검색어가 섞이지 않도록 시트도 탭별로 따로 만듦
                key(searchHost.tab) {
                    SearchOverlay(
                        viewModel = searchHost.viewModel,
                        onLinkClick = { userLinkuId ->
                            appState.navigator.navigate(LinkDetailKey(userLinkuId))
                        },
                    )
                }
            }
        },
    ) {
        AppNavHost(
            appState = appState,
            viewModel = viewModel,
            clipboardCandidate = { clipboardCandidate.value },
            onFolderMenuExpandedChange = { isExpanded -> isFolderMenuExpanded = isExpanded },
            onSearchOpen = { appState.searchHost?.viewModel?.onAction(SearchAction.OnOpen) },
        )

        // 검색 탑 시트가 열려있을 때 뒤로가기를 최우선으로 가로채 검색창만 닫음.
        // Scaffold의 content 슬롯(NavDisplay 포함)은 SubcomposeLayout이라 여기서 등록하는
        // 콜백이 NavDisplay의 기본 뒤로가기보다 항상 나중에 붙어 우선권을 가짐.
        // overlay()는 Scaffold 바깥의 일반 컴포지션이라 그보다 먼저 등록되어 밀리므로
        // 여기(NavDisplay와 같은 서브컴포지션, 그 뒤)에 둠.
        searchHost?.let { host -> SearchBackHandler(viewModel = host.viewModel) }
    }
}
