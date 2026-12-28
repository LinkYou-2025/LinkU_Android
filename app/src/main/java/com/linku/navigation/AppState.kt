package com.linku.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavKey
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.NavigationState
import com.linku.core.navigation.key.TabKey
import com.linku.core.navigation.rememberNavigationState
import com.linku.search.presentation.SearchViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * 화면 기록과 앱의 틀에 필요한 상태를 한곳에서 제공하는 상태 홀더입니다.
 *
 * @property navigation 앱이 연 화면의 기록. 현재 화면과 탭을 읽을 때 사용
 */
@Stable
internal class AppState(val navigation: NavigationState) {

    /** 화면을 열고 닫을 때 사용합니다. */
    val navigator = AppNavigator(navigation)

    /** 지금 보이는 화면이 검색을 열 수 있으면 그 탭과 ViewModel입니다. 다른 화면이면 `null`입니다. */
    var searchHost: SearchHost? by mutableStateOf(null)
        private set

    private val _fileTabReselections = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** 파일 탭이 선택된 상태에서 탭을 다시 누를 때마다 값을 보내는 흐름입니다. */
    val fileTabReselections: Flow<Unit> = _fileTabReselections.asSharedFlow()

    /** 파일 탭을 다시 눌렀음을 파일 화면에 알립니다. */
    fun notifyFileTabReselected() {
        _fileTabReselections.tryEmit(Unit)
    }

    /**
     * 검색을 열 수 있는 화면이 나타났음을 알립니다.
     *
     * @param host 나타난 화면의 탭과 검색 ViewModel
     */
    fun attachSearch(host: SearchHost) {
        searchHost = host
    }

    /**
     * 검색을 열 수 있는 화면이 사라졌음을 알립니다.
     *
     * @param host 사라진 화면이 나타날 때 알린 값. 그 사이 다른 화면이 나타났으면 무시함
     */
    fun detachSearch(host: SearchHost) {
        if (searchHost == host) searchHost = null
    }
}

/**
 * 검색 시트를 여는 화면입니다.
 *
 * @property tab 화면이 속한 탭. 시트에 입력하던 검색어를 탭별로 구분하는 데 사용
 * @property viewModel 그 화면의 범위에서 얻은 검색 ViewModel
 */
internal data class SearchHost(val tab: TabKey, val viewModel: SearchViewModel)

/**
 * 검색을 열 수 있는 화면 안에서 검색 ViewModel을 얻어 앱의 틀에 알립니다.
 *
 * 시트는 하단 바까지 덮어야 해서 앱의 틀이 그리지만, 화면 밖에서는 그 화면의 ViewModel을 얻을 수 없습니다.
 *
 * @param appState 검색 ViewModel을 넘겨받을 [AppState]
 * @param tab 화면이 속한 탭
 */
@Composable
internal fun SearchConnection(appState: AppState, tab: TabKey) {
    val viewModel: SearchViewModel = hiltViewModel()

    DisposableEffect(appState, tab, viewModel) {
        val host = SearchHost(tab, viewModel)
        appState.attachSearch(host)
        onDispose { appState.detachSearch(host) }
    }
}

/**
 * [AppState]를 만들고 컴포지션 동안 기억합니다.
 *
 * @param startKey 앱을 새로 시작할 때 처음 보일 화면. 복원할 기록이 있으면 쓰지 않음
 * @return 기억된 [AppState]
 */
@Composable
internal fun rememberAppState(startKey: NavKey): AppState {
    val navigation = rememberNavigationState(startKey)
    return remember(navigation) { AppState(navigation) }
}
