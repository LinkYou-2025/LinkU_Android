package com.linku

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linku.core.designsystem.alarm.AlarmAllowDialog
import com.linku.file.presentation.viewmodel.state.FileAction
import com.linku.navigation.HandleNewIntentDeepLinks
import com.linku.navigation.AppNavHost
import com.linku.navigation.ClipboardEntryEffect
import com.linku.navigation.DoubleBackToExitIfTop
import com.linku.navigation.LinkuNavigationItem
import com.linku.navigation.MainSideEffects
import com.linku.navigation.NetworkConnectionEffect
import com.linku.navigation.NicknameRefreshEffect
import com.linku.navigation.SessionNavigationEffect
import com.linku.navigation.SharedUrlEffect
import com.linku.navigation.UserBasicsEffect
import com.linku.navigation.rememberAppState
import com.linku.navigation.showsNavigationBar
import com.linku.navigation.systemBarIconPolicyOf
import com.linku.search.presentation.SearchBackHandler
import com.linku.search.presentation.SearchOverlay

/**
 * 앱 전역 상태와 화면 틀, 내비게이션 호스트를 조립하는 앱의 합성 루트입니다.
 *
 * 내비게이션 상태는 [com.linku.navigation.AppState], 화면 틀은 [AppScaffold], 내비게이션 그래프 연결은
 * [AppNavHost], 앱 전역 효과는 각 Effect 함수가 맡습니다. 이 함수는 상태를 읽어 각각에 넘깁니다.
 *
 * 콜드 스타트와 웜 스타트 딥링크를 내비게이션에 전달하며, 로그인 전에 보류된 초대가 있으면
 * 로그인 성공 후 해당 초대를 이어서 처리합니다. 테마는 호출한 Activity가 이 함수를 감싸 제공합니다.
 *
 * @param viewModel 앱 전역 상태와 세션 및 사이드 이펙트를 제공하는 [MainViewModel]
 * @param deepLinkHost https 앱 링크로 인식할 서버 호스트. 빌드 설정은 앱 모듈이 가지므로 앱이 전달합니다.
 */
@Composable
fun MainApp(
    viewModel: MainViewModel,
    deepLinkHost: String,
) {
    var showPushAlarmDialog by rememberSaveable { mutableStateOf(false) }

    NetworkConnectionEffect(viewModel)

    LaunchedEffect(Unit) {
        viewModel.initDeviceInfo()
    }

    val appState = rememberAppState()
    HandleNewIntentDeepLinks(appState.navigator)
    SessionNavigationEffect(appState, viewModel)

    val viewModels = rememberAppViewModels(viewModel)

    ClipboardEntryEffect(viewModel, viewModels.home)
    UserBasicsEffect(viewModel, viewModels.link)
    NicknameRefreshEffect(appState, viewModel)
    SharedUrlEffect(
        appState = appState,
        viewModel = viewModel,
        onNavigateToSaveLink = { url ->
            appState.navigateToSaveLinkWithUrl(viewModels.link, url)
        },
    )
    MainSideEffects(
        appState = appState,
        viewModel = viewModel,
        onShowPushAlarmDialog = { showPushAlarmDialog = true },
    )

    DoubleBackToExitIfTop(navigator = appState.navigator)

    // 다이알로그를 보여줘야 하면 출력.
    if (showPushAlarmDialog) {
        AlarmAllowDialog(
            onDismissRequest = {
                showPushAlarmDialog = false
                viewModel.denyPushAlarm()
            },
            onConfirmation = {
                showPushAlarmDialog = false
                viewModel.allowPushAlarm() // 성공/실패 토스트는 VM이 쏨
            }
        )
    }

    val currentRoute = appState.currentRoute
    val currentTab = appState.currentTab
    val systemBarIcons = systemBarIconPolicyOf(currentRoute)

    // 파일 화면의 상태가 바뀔 때마다 하단 바까지 다시 그리지 않도록 딤 여부가 바뀔 때만 반영.
    // 폴더 메뉴는 나의 폴더의 하위 폴더나 링크 목록에서만 화면 위에 펼쳐짐
    val fileState = viewModels.file.state.collectAsStateWithLifecycle()
    val isFolderMenuExpanded by remember(fileState) {
        derivedStateOf {
            fileState.value.overlay.bottomMenuExpanded &&
                fileState.value.selectedParentFolder != null
        }
    }

    AppScaffold(
        currentTab = currentTab,
        showNavigationBar = showsNavigationBar(currentRoute),
        statusBarDarkIcons = systemBarIcons.statusBarDarkIcons,
        navigationBarDarkIcons = systemBarIcons.navigationBarDarkIcons,
        dimmed = currentTab == LinkuNavigationItem.FILE && isFolderMenuExpanded,
        onTabClick = { item ->
            // 다른 탭을 선택한 경우에만 탭 내비게이션을 수행한다.
            if (currentTab != item) {
                appState.navigateToTab(item)
            } else if (item == LinkuNavigationItem.FILE) {
                // MainApp 범위 상태는 같은 탭 재선택만으로 초기화되지 않으므로 카테고리 루트로 되돌린다.
                viewModels.file.onAction(FileAction.OpenPersonalFolders)
            }
        },
        onAddClick = appState::requestSaveLink,
        overlay = {
            // 홈과 파일은 검색 시트를 열기만 요청하고, 시트의 상태와 표시는 여기 한 곳에서 다룸
            SearchOverlay(
                viewModel = viewModels.search,
                onLinkClick = appState::navigateToLinkDetail,
            )
        },
    ) {
        AppNavHost(
            appState = appState,
            viewModels = viewModels,
            deepLinkHost = deepLinkHost,
        )

        // 검색 탑 시트가 열려있을 때 뒤로가기를 최우선으로 가로채 검색창만 닫음.
        // Scaffold의 content 슬롯(NavHost 포함)은 SubcomposeLayout이라 여기서 등록하는
        // 콜백이 NavHost 내부의 기본 뒤로가기(스택 pop)보다 항상 나중에 붙어 우선권을 가짐.
        // overlay()는 Scaffold 바깥의 일반 컴포지션이라 그보다 먼저 등록되어
        // NavHost의 기본 pop에 밀렸었음 — 그래서 여기(NavHost와 같은 서브컴포지션, 그 뒤)에 둠.
        SearchBackHandler(viewModel = viewModels.search)
    }
}
