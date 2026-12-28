package com.linku.search.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linku.search.presentation.model.SearchAction

/**
 * 하단 내비게이션 바까지 덮으며 화면 전체 위에 뜨는 검색 탑 시트를 그립니다.
 *
 * 홈과 파일 같은 화면은 시트의 상태를 직접 갖지 않고 [SearchAction.OnOpen]으로 열기만 요청하며,
 * [viewModel]은 가시성, 검색 요청과 이력을 관리합니다. [SearchBarTopSheet]가 입력 원문과
 * 편집 상태를 유지하고 결과를 수집합니다. IME 완료 시 별도 저장 콜백은 연결하지 않습니다.
 *
 * @param viewModel 검색 상태와 결과를 제공하는 [SearchViewModel]
 * @param onLinkClick 검색 결과의 링크를 눌렀을 때 호출하는 함수. 시트는 먼저 닫힙니다.
 */
@Composable
fun SearchOverlay(
    viewModel: SearchViewModel,
    onLinkClick: (userLinkuId: Long) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SearchBarTopSheet(
        visible = state.isVisible,
        onDismiss = { viewModel.onAction(SearchAction.OnDismiss) },
        onQueryChange = { viewModel.onAction(SearchAction.OnQueryChange(it)) },
        onQueryDelete = { viewModel.onAction(SearchAction.OnRecentQueryDelete(it)) },
        onQueryClear = { viewModel.onAction(SearchAction.OnRecentQueriesClear) },
        onLinkClick = { userLinkuId ->
            viewModel.onAction(SearchAction.OnDismiss)
            onLinkClick(userLinkuId)
        },
        searchResults = viewModel.searchResults,
        state = state,
    )
}

/**
 * 검색 탑 시트가 열려 있을 때 뒤로가기를 가로채 시트만 닫습니다.
 *
 * 내비게이션 호스트의 기본 뒤로가기보다 우선하려면 호스트와 같은 컴포지션에서 호스트보다 뒤에
 * 호출해야 합니다.
 *
 * @param viewModel 검색 시트의 가시성을 제공하는 [SearchViewModel]
 */
@Composable
fun SearchBackHandler(viewModel: SearchViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    BackHandler(enabled = state.isVisible) {
        viewModel.onAction(SearchAction.OnDismiss)
    }
}
