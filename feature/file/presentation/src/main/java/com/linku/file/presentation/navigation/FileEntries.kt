package com.linku.file.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.key.FileKey
import com.linku.core.navigation.key.LinkDetailKey
import com.linku.core.navigation.key.SharedLinkDetailKey
import com.linku.file.presentation.FileScreen
import kotlinx.coroutines.flow.Flow

/**
 * 파일 탭을 등록합니다.
 *
 * @param navigator 화면을 열고 닫을 때 사용하는 [AppNavigator]
 * @param tabReselections 파일 탭이 선택된 상태에서 탭을 다시 누를 때마다 값을 보내는 흐름
 * @param consumeInitialLocation 처음 열 위치를 꺼내는 함수. 화면이 나타날 때 한 번 부르며, 정해진 위치가
 * 없으면 `null`을 받음
 * @param onFolderMenuExpandedChange 화면을 어둡게 덮는 폴더 메뉴의 펼침 변경 콜백. 화면을 떠날 때도
 * `false`를 전달함
 * @param onSearchOpen 검색 화면을 여는 함수
 * @param searchConnection 파일 화면과 함께 그릴 내용. 앱이 파일의 범위에서 검색 ViewModel을 얻을 때 사용
 */
fun EntryProviderScope<NavKey>.fileEntries(
    navigator: AppNavigator,
    tabReselections: Flow<Unit>,
    consumeInitialLocation: () -> FileInitialLocation?,
    onFolderMenuExpandedChange: (Boolean) -> Unit,
    onSearchOpen: () -> Unit,
    searchConnection: @Composable () -> Unit,
) {
    entry<FileKey> {
        searchConnection()

        FileScreen(
            fileViewModel = hiltViewModel(),
            tabReselections = tabReselections,
            consumeInitialLocation = consumeInitialLocation,
            onFolderMenuExpandedChange = onFolderMenuExpandedChange,
            onLinkClick = { userLinkuId -> navigator.navigate(LinkDetailKey(userLinkuId)) },
            onSharedLinkClick = { link ->
                navigator.navigate(
                    SharedLinkDetailKey(
                        title = link.title,
                        url = link.url,
                        imageUrl = link.linkuImageUrl,
                        tags = link.tags,
                        categoryId = link.categoryId,
                    ),
                )
            },
            onSearchOpen = onSearchOpen,
        )
    }
}
