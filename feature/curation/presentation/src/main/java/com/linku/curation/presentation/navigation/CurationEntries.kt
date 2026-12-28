package com.linku.curation.presentation.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.key.CurationDetailKey
import com.linku.core.navigation.key.CurationHistoryKey
import com.linku.core.navigation.key.CurationKey
import com.linku.core.navigation.key.CurationKeywordDetailKey
import com.linku.core.navigation.key.CurationKeywordLinksKey
import com.linku.core.navigation.key.CurationRemindKey
import com.linku.core.navigation.key.LinkDetailKey
import com.linku.curation.presentation.ui.screen.CurationKeywordDetailScreen
import com.linku.curation.presentation.ui.screen.CurationKeywordLinksScreen
import com.linku.curation.presentation.ui.screen.CurationMonthlyDetailScreen
import com.linku.curation.presentation.ui.screen.CurationRemindScreen
import com.linku.curation.presentation.ui.screen.CurationScreen
import com.linku.curation.presentation.ui.screen.MonthlyCurationScreen
import com.linku.curation.presentation.viewModel.CurationDetailViewModel
import com.linku.curation.presentation.viewModel.CurationHistoryViewModel
import com.linku.curation.presentation.viewModel.CurationKeywordLinksViewModel
import com.linku.curation.presentation.viewModel.CurationKeywordViewModel

/**
 * 큐레이션 탭과 하위 화면을 등록합니다. 월별 상세는 알림에서도 엽니다.
 *
 * @param navigator 화면을 열고 닫을 때 사용하는 [AppNavigator]
 * @param nickname 화면에 표시할 닉네임을 읽는 함수. 등록은 스택이 바뀔 때만 다시 실행되므로 람다로 받음
 */
fun EntryProviderScope<NavKey>.curationEntries(
    navigator: AppNavigator,
    nickname: () -> String,
) {
    val openLinkDetail: (Long) -> Unit = { userLinkuId ->
        navigator.navigate(LinkDetailKey(userLinkuId))
    }

    entry<CurationKey> {
        CurationScreen(
            nickname = nickname(),
            viewModel = hiltViewModel(),
            onMonthlyDetailClick = { month, curationId ->
                navigator.navigate(CurationDetailKey(month, curationId))
            },
            onKeywordDetailClick = { month -> navigator.navigate(CurationKeywordDetailKey(month)) },
            onRemindClick = { navigator.navigate(CurationRemindKey) },
            onCurationHistoryClick = { year -> navigator.navigate(CurationHistoryKey(year)) },
        )
    }

    entry<CurationDetailKey> { key ->
        CurationMonthlyDetailScreen(
            viewModel = hiltViewModel<CurationDetailViewModel, CurationDetailViewModel.Factory> { factory ->
                factory.create(month = key.month, curationId = key.curationId)
            },
            onBack = { navigator.goBack() },
            onGoHome = navigator::returnHome,
            onNavigateToLinkDetail = openLinkDetail,
        )
    }

    entry<CurationKeywordDetailKey> { key ->
        CurationKeywordDetailScreen(
            nickname = nickname(),
            month = key.month,
            viewModel = hiltViewModel<CurationKeywordViewModel, CurationKeywordViewModel.Factory> { factory ->
                factory.create(key.month)
            },
            onBack = { navigator.goBack() },
            onNavigateToSaveLink = { navigator.openSaveLink() },
            onKeywordClick = { keyword -> navigator.navigate(CurationKeywordLinksKey(keyword)) },
        )
    }

    entry<CurationKeywordLinksKey> { key ->
        CurationKeywordLinksScreen(
            keyword = key.keyword,
            viewModel = hiltViewModel<
                CurationKeywordLinksViewModel,
                CurationKeywordLinksViewModel.Factory,
            > { factory ->
                factory.create(key.keyword)
            },
            onBack = { navigator.goBack() },
            onNavigateToLinkDetail = openLinkDetail,
        )
    }

    entry<CurationRemindKey> {
        CurationRemindScreen(
            viewModel = hiltViewModel(),
            onBack = { navigator.goBack() },
            onNavigateToLinkDetail = openLinkDetail,
        )
    }

    entry<CurationHistoryKey> { key ->
        MonthlyCurationScreen(
            viewModel = hiltViewModel<CurationHistoryViewModel, CurationHistoryViewModel.Factory> { factory ->
                factory.create(key.year)
            },
            onBackClick = { navigator.goBack() },
            onMonthClick = { month, curationId ->
                navigator.navigate(CurationDetailKey(month, curationId))
            },
        )
    }
}
