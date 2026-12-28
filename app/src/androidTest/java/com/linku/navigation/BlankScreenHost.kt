package com.linku.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.LocalSharedViewModelStoreOwner
import com.linku.core.navigation.rememberNavigationEntries
import com.linku.curation.presentation.navigation.curationEntries
import com.linku.file.presentation.deeplink.invitationEntry
import com.linku.file.presentation.navigation.fileEntries
import com.linku.home.presentation.navigation.homeEntries
import com.linku.link.presentation.navigation.linkEntries
import com.linku.login.presentation.navigation.loginEntries
import com.linku.mypage.presentation.navigation.myPageEntries
import com.linku.splash.presentation.navigation.splashEntry
import kotlinx.coroutines.flow.emptyFlow

/**
 * 화면마다 하나씩 두어, 화면이 유지되었는지와 닫혔는지를 알아보는 ViewModel입니다.
 *
 * @property onClear 정리될 때의 콜백
 */
internal class ScreenViewModel(private val onClear: (ScreenViewModel) -> Unit) : ViewModel() {
    override fun onCleared() = onClear(this)
}

/** 빈 화면들이 남긴 기록입니다. */
internal class ScreenLog {
    /** 지금 보이는 화면의 ViewModel */
    lateinit var current: ScreenViewModel

    /** 지금 보이는 화면이 부모로 지정한 화면의 ViewModel. 부모가 없으면 `null` */
    var parent: ScreenViewModel? = null

    /** 정리된 ViewModel을 순서대로 모은 목록 */
    val cleared = mutableListOf<ScreenViewModel>()

    val factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { ScreenViewModel(onClear = { cleared += it }) }
    }
}

/**
 * 실제 화면 대신 빈 화면을 그리는 [AppNavHost]입니다.
 *
 * 화면의 구분자와 부모는 각 기능 모듈이 등록한 값을 그대로 쓰므로, 화면을 구분하고 ViewModel을 나누는 방식은
 * 앱과 같습니다. 등록되지 않은 키를 열면 실패합니다.
 *
 * @param appState 화면 기록과 이동을 제공하는 [AppState]
 * @param log 보이는 화면과 닫힌 화면을 기록할 곳
 */
@Composable
internal fun BlankScreenHost(appState: AppState, log: ScreenLog) {
    val registered = remember(appState) { registeredEntries(appState.navigator) }
    val entries = rememberNavigationEntries(appState.navigation) { key ->
        val entry = registered(key)
        NavEntry(key, contentKey = entry.contentKey, metadata = entry.metadata) {
            BlankScreen(hasParent = entry.metadata.isNotEmpty(), log = log)
        }
    }

    NavDisplay(
        entries = entries,
        transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        predictivePopTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        onBack = { appState.navigator.goBack() },
    )
}

/**
 * 내용 없이 ViewModel만 얻는 화면입니다.
 *
 * @param hasParent ViewModel을 함께 쓰는 부모 화면이 있는지 여부
 * @param log 얻은 ViewModel을 기록할 곳
 */
@Composable
private fun BlankScreen(hasParent: Boolean, log: ScreenLog) {
    val own = log.viewModelOf(checkNotNull(LocalViewModelStoreOwner.current))
    val parent = if (hasParent) log.viewModelOf(LocalSharedViewModelStoreOwner.current) else null

    SideEffect {
        log.current = own
        log.parent = parent
    }
}

@Composable
private fun ScreenLog.viewModelOf(owner: ViewModelStoreOwner): ScreenViewModel =
    remember(owner) { ViewModelProvider(owner, factory)[ScreenViewModel::class.java] }

/** 모든 기능 모듈의 화면을 등록합니다. 화면의 내용은 그리지 않으므로 콜백은 비워 둡니다. */
private fun registeredEntries(navigator: AppNavigator): (NavKey) -> NavEntry<NavKey> = entryProvider {
    splashEntry(onNavigateToHome = {}, onNavigateToLogin = {})
    loginEntries(navigator = navigator, onLoginSuccess = {})
    homeEntries(
        navigator = navigator,
        nickname = { "" },
        isNicknameLoading = { false },
        clipboardCandidate = { null },
        onHomeEntered = {},
        onSearchOpen = {},
        searchConnection = {},
    )
    fileEntries(
        navigator = navigator,
        tabReselections = emptyFlow(),
        consumeInitialLocation = { null },
        onFolderMenuExpandedChange = {},
        onSearchOpen = {},
        searchConnection = {},
    )
    curationEntries(navigator = navigator, nickname = { "" })
    myPageEntries(navigator = navigator)
    linkEntries(navigator = navigator)
    invitationEntry(onOpenFile = {}, onLoginRequired = {}, onFailed = {})
}
