package com.linku.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

/**
 * 모든 스택의 화면을 만들어 두고, 지금 뒤로 가기로 이어지는 화면만 순서대로 돌려줍니다.
 *
 * 보이지 않는 탭의 화면도 계속 만들어 두므로 탭을 떠나도 화면 상태와 ViewModel이 남습니다.
 *
 * @param state 화면 기록
 * @param entryProvider 키를 화면으로 바꾸는 함수. 스택이 바뀔 때만 다시 불리므로, 변하는 값은 람다로 읽어야 함
 * @return `NavDisplay`에 넘길 화면 목록. 마지막 화면이 사용자에게 보임
 */
@Composable
fun rememberNavigationEntries(
    state: NavigationState,
    entryProvider: (NavKey) -> NavEntry<NavKey>,
): List<NavEntry<NavKey>> {
    val viewModelStoreProvider = rememberViewModelStoreProvider()

    val tabEntries = state.tabStacks.map { (tab, stack) ->
        key(tab) {
            stack to rememberStackEntries(tab.toString(), stack, viewModelStoreProvider, entryProvider)
        }
    }
    val entries = tabEntries.toMap() + (
        state.entryStack to rememberStackEntries(
            stackName = "Entry",
            stack = state.entryStack,
            viewModelStoreProvider = viewModelStoreProvider,
            entryProvider = entryProvider,
        )
    )

    return state.stacksInBackOrder.flatMap { stack -> entries.getValue(stack) }
}

/**
 * 스택 하나의 화면을 만들고 화면 상태와 ViewModel을 스택별로 보관합니다.
 *
 * @param stackName 다른 스택과 구분하는 이름
 * @param stack 화면으로 바꿀 스택
 * @param viewModelStoreProvider 모든 스택이 함께 쓰는 ViewModel 보관소
 * @param entryProvider 키를 화면으로 바꾸는 함수
 */
@Composable
private fun rememberStackEntries(
    stackName: String,
    stack: NavBackStack<NavKey>,
    viewModelStoreProvider: ViewModelStoreProvider,
    entryProvider: (NavKey) -> NavEntry<NavKey>,
): List<NavEntry<NavKey>> {
    val entries = rememberDecoratedNavEntries(
        backStack = stack,
        // ViewModel이 화면별로 저장한 상태를 쓰므로 화면 상태를 먼저 적용함
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            remember(stackName, viewModelStoreProvider) {
                StackViewModelStoreNavEntryDecorator(stackName, viewModelStoreProvider)
            },
        ),
        entryProvider = entryProvider,
    )

    // 두 탭에 같은 화면이 열려 있으면 NavDisplay는 같은 화면으로 보고 자리를 다시 씀.
    // 앞 탭의 상태가 섞이지 않도록 스택마다 다른 내용으로 구분
    return entries.map { entry ->
        // 화면별 key가 없으면 Compose가 같은 순서의 내용을 다시 써서, 나가는 화면이 새 화면의 내용을 그림
        key(entry.contentKey) {
            NavEntry(navEntry = entry) { key(stackName) { entry.Content() } }
        }
    }
}
