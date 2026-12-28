package com.linku.navigation

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linku.MainAction
import com.linku.MainEvent
import com.linku.MainViewModel
import com.linku.R
import com.linku.SharedUrlError
import com.linku.core.domain.session.SessionEndReason
import com.linku.core.navigation.LinkuRoute
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.home.presentation.component.ObserveClipboardLinkOnAppEntry
import com.linku.home.presentation.model.ClipboardLinkCandidate
import com.linku.file.presentation.deeplink.InvitationRoute
import com.linku.login.presentation.navigation.LoginRoute

/** 네트워크 연결이 끊기면 안내 토스트를 표시합니다. */
@Composable
internal fun NetworkConnectionEffect(viewModel: MainViewModel) {
    val context = LocalContext.current
    val isConnected by viewModel.isConnected.collectAsStateWithLifecycle()

    LaunchedEffect(isConnected) {
        if (!isConnected) {
            Toast.makeText(context, "네트워크 연결을 확인해주세요.", Toast.LENGTH_SHORT).show()
        }
    }
}

/**
 * 앱 진입 시 클립보드의 링크 후보를 감지하고, 홈에서 안내해도 되는 후보만 제공합니다.
 *
 * 인증이 끝나기 전이거나 다른 앱의 공유로 들어왔으면 후보를 제공하지 않습니다.
 *
 * @param viewModel 인증 상태와 공유 진입 여부를 제공하는 [MainViewModel]
 * @return 안내할 수 있는 후보의 상태. 안내할 링크가 없으면 값이 `null`
 */
@Composable
internal fun rememberClipboardCandidate(viewModel: MainViewModel): State<ClipboardLinkCandidate?> {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var clipboardEntryCandidate by remember {
        mutableStateOf<ClipboardLinkCandidate?>(null)
    }

    ObserveClipboardLinkOnAppEntry(
        skipClipboardRead = state.isShareIntentEntry,
        onCandidateDetected = { candidate ->
            clipboardEntryCandidate = candidate
            if (state.isShareIntentEntry) {
                viewModel.onAction(MainAction.OnShareEntryHandle)
            }
        },
    )

    return remember {
        derivedStateOf {
            clipboardEntryCandidate.takeIf { state.isAuthenticated && !state.isShareIntentEntry }
        }
    }
}

/**
 * 닉네임을 보여 주는 홈, 파일, 큐레이션에 진입할 때마다 닉네임을 다시 조회합니다.
 *
 * 기기 3대까지 지원하므로 다른 기기에서 닉네임을 바꾸면 즉시 반영되도록 진입마다 재호출합니다.
 * 로그인 시점 선호출([MainAction.OnAuthenticated])과는 별개로 유지합니다.
 *
 * @param appState 현재 라우트를 제공하는 [AppState]
 * @param viewModel 닉네임을 조회하는 [MainViewModel]
 */
@Composable
internal fun NicknameRefreshEffect(appState: AppState, viewModel: MainViewModel) {
    val currentRoute = appState.currentRoute

    LaunchedEffect(currentRoute) {
        if (currentRoute == LinkuRoute.HOME ||
            currentRoute == LinkuRoute.FILE ||
            currentRoute == LinkuRoute.CURATION
        ) {
            viewModel.onAction(MainAction.OnNicknameScreenEnter)
        }
    }
}

/**
 * 외부 앱에서 공유받은 URL을 인증과 내비게이션이 준비되면 링크 저장 화면으로 전달합니다.
 *
 * @param appState 현재 라우트를 제공하는 [AppState]
 * @param viewModel 보류된 공유 URL과 인증 상태를 제공하는 [MainViewModel]
 * @param onNavigateToSaveLink 링크 저장 화면으로 이동하는 함수. 채울 URL을 전달합니다.
 */
@Composable
internal fun SharedUrlEffect(
    appState: AppState,
    viewModel: MainViewModel,
    onNavigateToSaveLink: (url: String) -> Unit,
) {
    val currentRoute = appState.currentRoute
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.pendingSharedUrl, state.isAuthenticated, currentRoute) {
        val sharedUrl = state.pendingSharedUrl ?: return@LaunchedEffect
        // 초대를 처리하는 동안 저장 화면이 위에 쌓이면 초대의 결과가 반영되지 않으므로 끝나기를 기다림
        val isNavigationReady = currentRoute != null &&
            currentRoute != AppRoute.SPLASH &&
            currentRoute != LoginRoute.ROOT &&
            currentRoute != InvitationRoute.PATTERN

        if (!state.isAuthenticated || !isNavigationReady) {
            return@LaunchedEffect
        }

        viewModel.onAction(MainAction.OnSharedUrlOpen)
        onNavigateToSaveLink(sharedUrl)
    }
}

/**
 * [MainViewModel]이 보내는 일회성 이벤트를 받아 토스트, 다이얼로그, 화면 이동으로 연결합니다.
 *
 * @param appState 로그인 화면과 알림 대상 화면으로 이동할 [AppState]
 * @param viewModel 이벤트를 보내는 [MainViewModel]
 * @param onShowPushAlarmDialog 푸시 알림 허용 다이얼로그를 표시하는 함수
 */
@Composable
internal fun MainEventEffect(
    appState: AppState,
    viewModel: MainViewModel,
    onShowPushAlarmDialog: () -> Unit,
) {
    val context = LocalContext.current

    // 그래프가 준비되기 전에는 이동할 수 없으므로 첫 라우트가 정해질 때까지 이벤트를 받지 않음
    if (appState.currentRoute == null) return

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is MainEvent.SessionEnded -> {
                // 만료된 세션으로 연 초대는 결과를 받기 전에 화면이 사라질 수 있어 토큰을 먼저 보관
                if (event.reason == SessionEndReason.EXPIRED) {
                    appState.navigator.currentBackStackEntry
                        ?.let(InvitationRoute::tokenOf)
                        ?.let { token -> viewModel.onAction(MainAction.OnInvitationPostpone(token)) }
                }
                openLoginAfterSessionEnd(appState.navigator)

                event.reason.completionMessageRes?.let { messageRes ->
                    Toast.makeText(context, messageRes, Toast.LENGTH_SHORT).show()
                }
            }

            is MainEvent.ShowToast ->
                Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()

            MainEvent.ShowPushAlarmDialog -> onShowPushAlarmDialog()

            is MainEvent.ShowSharedUrlError -> {
                val messageResource = when (event.error) {
                    SharedUrlError.MISSING_URL -> R.string.shared_url_missing
                    SharedUrlError.MULTIPLE_URLS -> R.string.shared_url_multiple
                }
                Toast.makeText(context, messageResource, Toast.LENGTH_SHORT).show()
            }

            is MainEvent.NavigateByNotification ->
                appState.navigateToNotificationTarget(event.type, event.targetId)
        }
    }
}

/** 세션이 끝난 뒤 보여 줄 완료 안내입니다. 사용자가 요청하지 않은 만료는 안내하지 않아 `null`입니다. */
@get:StringRes
private val SessionEndReason.completionMessageRes: Int?
    get() = when (this) {
        SessionEndReason.LOGOUT -> R.string.session_logout_completed
        SessionEndReason.WITHDRAWAL -> R.string.session_withdrawal_completed
        SessionEndReason.EXPIRED -> null
    }
