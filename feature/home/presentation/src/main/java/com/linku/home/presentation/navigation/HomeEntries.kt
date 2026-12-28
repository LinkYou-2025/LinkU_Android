package com.linku.home.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.key.AlarmListKey
import com.linku.core.navigation.key.AlarmSettingKey
import com.linku.core.navigation.key.HomeKey
import com.linku.core.navigation.key.LinkDetailKey
import com.linku.core.navigation.key.NoticeKey
import com.linku.core.navigation.key.currentMonthCurationKey
import com.linku.home.presentation.model.ClipboardLinkCandidate
import com.linku.home.presentation.screen.AlarmScreen
import com.linku.home.presentation.screen.HomeScreen
import com.linku.home.presentation.screen.NoticeScreen
import com.linku.home.presentation.viewmodel.NoticeViewModel

/**
 * 홈 탭과 알림 목록, 공지 상세 화면을 등록합니다.
 *
 * 등록은 스택이 바뀔 때만 다시 실행되므로, 변하는 값은 람다로 받아 각 화면이 그릴 때마다 최신 값을 읽게 합니다.
 *
 * @param navigator 화면을 열고 닫을 때 사용하는 [AppNavigator]
 * @param nickname 홈 화면에 표시할 닉네임을 읽는 함수
 * @param isNicknameLoading 닉네임을 아직 불러오는 중인지 읽는 함수
 * @param clipboardCandidate 안내할 수 있는 클립보드 링크를 읽는 함수. 안내할 링크가 없으면 `null`을 돌려줌
 * @param onHomeEntered 홈 화면에 진입할 때 호출하는 함수
 * @param onSearchOpen 검색 화면을 여는 함수
 * @param searchConnection 홈 화면과 함께 그릴 내용. 앱이 홈의 범위에서 검색 ViewModel을 얻을 때 사용
 */
fun EntryProviderScope<NavKey>.homeEntries(
    navigator: AppNavigator,
    nickname: () -> String,
    isNicknameLoading: () -> Boolean,
    clipboardCandidate: () -> ClipboardLinkCandidate?,
    onHomeEntered: () -> Unit,
    onSearchOpen: () -> Unit,
    searchConnection: @Composable () -> Unit,
) {
    entry<HomeKey> {
        LaunchedEffect(Unit) { onHomeEntered() }

        searchConnection()

        HomeScreen(
            userName = nickname(),
            isNicknameLoading = isNicknameLoading(),
            clipboardCandidate = clipboardCandidate(),
            onLinkClick = { userLinkuId -> navigator.navigate(LinkDetailKey(userLinkuId)) },
            onNavigateToSaveLink = navigator::openSaveLink,
            onAlarmClick = { navigator.navigate(AlarmListKey) },
            onSearchOpen = onSearchOpen,
        )
    }

    entry<AlarmListKey> {
        AlarmScreen(
            onBack = { navigator.goBack() },
            onNavigateToSetting = { navigator.navigate(AlarmSettingKey) },
            onNavigateToHome = navigator::returnHome,
            onNavigateToLinkDetail = { userLinkuId -> navigator.navigate(LinkDetailKey(userLinkuId)) },
            onNavigateToCuration = { curationId ->
                navigator.navigate(currentMonthCurationKey(curationId))
            },
            onNavigateToNotice = { targetId -> navigator.navigate(NoticeKey(targetId)) },
        )
    }

    entry<NoticeKey> { key ->
        NoticeScreen(
            onBack = { navigator.goBack() },
            viewModel = hiltViewModel<NoticeViewModel, NoticeViewModel.Factory> { factory ->
                factory.create(key.targetId)
            },
        )
    }
}
