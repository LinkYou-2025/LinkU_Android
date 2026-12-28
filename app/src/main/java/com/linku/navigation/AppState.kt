package com.linku.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.navigation.LinkuRoute
import com.linku.link.presentation.navigation.LinkRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * 앱 최상위 내비게이션 상태를 한곳에서 관리하는 상태 홀더입니다.
 *
 * 내비게이션 컨트롤러와 현재 라우트, 링크 저장 이동 요청을 보관하고 화면을 이동하는 동작을 함수로
 * 제공합니다. 하단 바 표시와 시스템 바 아이콘 색은 [currentRoute]만으로 정해지므로 보관하지 않습니다.
 *
 * @property navigator 앱 최상위 내비게이션 컨트롤러
 */
@Stable
class AppState internal constructor(
    val navigator: NavHostController,
    private val currentEntry: State<NavBackStackEntry?>,
    private val saveLinkRequestedState: MutableState<Boolean>,
) {
    /** 현재 화면의 라우트 패턴입니다. 시작 전이면 `null`입니다. */
    val currentRoute: String?
        get() = currentEntry.value?.destination?.route

    /** 검색 시트를 여는 홈이나 파일 화면의 백스택 항목입니다. 다른 화면이면 `null`입니다. */
    val searchHostEntry: NavBackStackEntry?
        get() = currentEntry.value?.takeIf { entry ->
            entry.destination.route == LinkuRoute.HOME || entry.destination.route == LinkuRoute.FILE
        }

    private val _fileTabReselections = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** 파일 탭이 선택된 상태에서 탭을 다시 누를 때마다 값을 보내는 흐름입니다. */
    val fileTabReselections: Flow<Unit> = _fileTabReselections.asSharedFlow()

    /** 링크 저장 화면으로 이동해 달라는 요청이 아직 처리되지 않았는지 나타냅니다. */
    val isSaveLinkRequested: Boolean
        get() = saveLinkRequestedState.value

    /** 현재 라우트가 속한 하단 탭입니다. 탭에 속하지 않으면 `null`입니다. */
    val currentTab: LinkuNavigationItem?
        get() {
            val route = currentRoute
            return when {
                isTabRoute(route, LinkuRoute.CURATION) -> LinkuNavigationItem.CURATION

                // 큐레이션은 하위 라우트 존재(디테일 뭐 등등)
                isTabRoute(route, LinkuRoute.HOME) ||
                    route == LinkRoute.SAVE_LINK_PATTERN ||
                    route == LinkRoute.LINK_DETAIL_PATTERN -> LinkuNavigationItem.HOME

                isTabRoute(route, LinkuRoute.FILE) -> LinkuNavigationItem.FILE
                isTabRoute(route, LinkuRoute.MY_PAGE) -> LinkuNavigationItem.MY_PAGE
                else -> null
            }
        }

    /**
     * 링크 상세 화면으로 이동합니다.
     *
     * @param userLinkuId 이동할 사용자 링크 ID
     */
    fun navigateToLinkDetail(userLinkuId: Long) {
        navigator.navigate(LinkRoute.linkDetail(userLinkuId))
    }

    /**
     * 푸시 알림 종류에 맞는 화면으로 이동합니다.
     *
     * @param type 알림 종류
     * @param targetId 알림 대상 ID
     */
    fun navigateToNotificationTarget(type: AlarmType, targetId: Long) {
        navigateByNotification(navigator, type, targetId)
    }

    /**
     * 하단 탭의 루트 화면으로 이동합니다. 홈 화면만 백 스택에 남기고 탭별 상태는 보존합니다.
     *
     * @param item 이동할 하단 탭
     */
    fun navigateToTab(item: LinkuNavigationItem) {
        val route = when (item) {
            LinkuNavigationItem.HOME -> LinkuRoute.HOME
            LinkuNavigationItem.FILE -> LinkuRoute.FILE
            LinkuNavigationItem.CURATION -> LinkuRoute.CURATION
            LinkuNavigationItem.MY_PAGE -> LinkuRoute.MY_PAGE
        }

        // 홈 화면만 백스택에 남겨두고 이동
        navigator.navigate(route) {
            popUpTo(LinkuRoute.HOME) {
                saveState = true
                inclusive = false
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    /**
     * 앱 진입 시 받은 URL을 채운 링크 저장 화면으로 이동합니다.
     *
     * 클립보드 복사와 공유 Intent가 이 진입점을 함께 사용합니다. 이미 저장 화면이 열려 있으면
     * 백스택을 중복으로 쌓지 않고 이동 인자만 바꾸며, 폼을 교체하는 일은 저장 화면이 맡습니다.
     *
     * @param url 클립보드 또는 공유 Intent에서 받은 HTTP 또는 HTTPS URL
     */
    fun navigateToSaveLinkWithUrl(url: String) {
        navigator.navigate(LinkRoute.saveLink(url)) {
            launchSingleTop = true
        }
    }

    /** 파일 탭을 다시 눌렀음을 파일 화면에 알립니다. */
    fun notifyFileTabReselected() {
        _fileTabReselections.tryEmit(Unit)
    }

    /** 링크 저장 화면으로 이동해 달라고 요청합니다. 실제 이동은 다음 컴포지션에서 수행됩니다. */
    fun requestSaveLink() {
        saveLinkRequestedState.value = true
    }

    /** 처리한 링크 저장 이동 요청을 해제합니다. */
    internal fun clearSaveLinkRequest() {
        saveLinkRequestedState.value = false
    }

    /**
     * 현재 경로가 지정한 하단 탭의 루트 또는 하위 경로인지 확인합니다.
     *
     * @param current 현재 내비게이션 경로
     * @param root 비교할 하단 탭의 루트 경로
     * @return 루트 경로와 같거나 경로 및 쿼리 하위에 속하면 `true`
     */
    private fun isTabRoute(current: String?, root: String): Boolean =
        current == root || current?.startsWith("$root/") == true || current?.startsWith("$root?") == true
}

/**
 * [AppState]를 만들고 컴포지션 동안 기억합니다.
 *
 * 링크 저장 이동 요청은 값을 바꾼 다음 컴포지션에서 이동으로 처리합니다.
 *
 * @param navigator 앱 최상위 내비게이션 컨트롤러
 * @return 기억된 [AppState]
 */
@Composable
fun rememberAppState(
    navigator: NavHostController = rememberNavController(),
): AppState {
    val currentEntry = navigator.currentBackStackEntryAsState()
    val saveLinkRequested = remember { mutableStateOf(false) }

    val appState = remember(navigator) {
        AppState(
            navigator = navigator,
            currentEntry = currentEntry,
            saveLinkRequestedState = saveLinkRequested,
        )
    }

    LaunchedEffect(appState.isSaveLinkRequested) {
        if (appState.isSaveLinkRequested) {
            navigator.navigate(LinkRoute.saveLink()) { launchSingleTop = true }
            appState.clearSaveLinkRequest()
        }
    }

    return appState
}
